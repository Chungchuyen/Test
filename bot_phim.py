import cloudscraper
import re
import time

def main():
    scraper = cloudscraper.create_scraper(browser={'browser': 'chrome', 'platform': 'android', 'desktop': False})
    base_url = "https://phimmoichill.you" 
    
    print(f"--- Đang khởi động chế độ 'Sniffing' ---")
    try:
        res = scraper.get(base_url)
        # 1. Tìm tất cả ID phim (thường là dãy số hoặc mã sau chữ /xem-phim/)
        # Ví dụ: /xem-phim/tran-chien-sinh-tu-12345
        movie_blocks = re.findall(r'href=["\'](/xem-phim/[^"\']+)["\']', res.text)
        movie_blocks = list(set(movie_blocks))

        with open('playlist.m3u', 'w', encoding='utf-8') as f:
            f.write("#EXTM3U\n")
            count = 0
            
            for path in movie_blocks[:20]:
                # 2. Bóc tách Slug hoặc ID từ đường dẫn
                slug = path.split('/')[-1]
                title = slug.replace('-', ' ').title()
                
                # 3. CHIÊU QUYẾT ĐỊNH: Web này dùng server sochim.xyz
                # Chúng ta sẽ thử 'đoán' link dựa trên ID phim nếu cào trực tiếp không ra
                # Ở đây mình tạm lấy cái link .svg sếp đưa làm mẫu để Bot tìm kiếm link tương tự
                
                detail_url = base_url + path
                print(f"Đang bét khóa: {title}")
                
                detail_res = scraper.get(detail_url)
                # Tìm bất cứ link nào có chứa 'sochim.xyz' hoặc '.svg' hoặc '.m3u8'
                video_match = re.search(r'https?://[^\s"\'<>]+?\.(?:svg|m3u8)[^\s"\'<>]*', detail_res.text)
                
                if video_match:
                    video_url = video_match.group(0)
                    f.write(f"#EXTINF:-1, {title}\n{video_url}\n")
                    count += 1
                    print(f"  => Đã tóm được: {video_url}")
                
                time.sleep(1)

        print(f"--- Kết thúc! Thu hoạch được {count} phim ---")
        if count == 0:
            print("Cảnh báo: Web này giấu link quá kỹ bằng Javascript. GitHub Actions không thể đọc được!")
            
    except Exception as e:
        print(f"Lỗi: {e}")

if __name__ == "__main__":
    main()
