import cloudscraper
import re
import time

def main():
    scraper = cloudscraper.create_scraper(browser={'browser': 'chrome', 'platform': 'android', 'desktop': False})
    # Thử một domain khác hoặc cấu trúc tìm kiếm rộng hơn
    base_url = "https://phimmoichill.you" 
    
    print(f"--- Đổi chiến thuật: Quét Iframe và Player ---")
    try:
        res = scraper.get(base_url)
        # Tìm các link phim từ trang chủ
        links = re.findall(r'href=["\'](/xem-phim/[^"\']+)["\']', res.text)
        links = list(set(links))

        with open('playlist.m3u', 'w', encoding='utf-8') as f:
            f.write("#EXTM3U\n")
            count = 0
            for path in links[:15]:
                full_url = base_url + path
                print(f"Đang soi: {path}")
                
                detail_res = scraper.get(full_url)
                # CHIÊU MỚI: Tìm link trong iframe hoặc các đoạn mã nhúng player
                video_url = re.search(r'(https?://[^\s"\'<>]+?\.(?:m3u8|svg|mp4)[^\s"\'<> ]*)', detail_res.text)
                
                if video_url:
                    final_link = video_url.group(1)
                    f.write(f"#EXTINF:-1, Phim {count+1}\n{final_link}\n")
                    count += 1
                    print(f"  => Đã hốt được link!")
                time.sleep(1)

        print(f"--- Xong! Thu hoạch: {count} phim ---")
    except Exception as e:
        print(f"Lỗi: {e}")

if __name__ == "__main__":
    main()
