import cloudscraper
import re
import time

def get_hidden_video(url, scraper):
    try:
        r = scraper.get(url, timeout=15)
        html = r.text
        
        # CHIÊU MỚI: Tìm mọi link kết thúc bằng .svg hoặc .png nhưng nằm trong vùng phát video
        # Web này đang giấu m3u8 dưới dạng file ảnh
        patterns = [
            r'(https?://[^\s"\'<>]+?\.svg[^\s"\'<> ]*)', # Tìm link .svg nghi vấn
            r'(https?://[^\s"\'<>]+?\.m3u8[^\s"\'<> ]*)', # Vẫn tìm m3u8 dự phòng
            r'["\']source["\']\s*:\s*["\'](https?://[^"\']+)["\']' # Tìm trong biến source
        ]
        
        for p in patterns:
            match = re.search(p, html)
            if match:
                video_link = match.group(1)
                # Loại bỏ các file ảnh thực sự (nếu có dung lượng quá nhỏ hoặc icon)
                if "logo" not in video_link.lower() and "icon" not in video_link.lower():
                    return video_link
        return None
    except:
        return None

def main():
    # Dùng User-Agent của Android để lách bộ lọc Desktop
    scraper = cloudscraper.create_scraper(browser={'browser': 'chrome', 'platform': 'android', 'desktop': False})
    base_url = "https://phimmoichill.you" 
    
    print(f"--- Đang tấn công mục tiêu SVG: {base_url} ---")
    try:
        res = scraper.get(base_url)
        # Tìm danh sách phim
        links = re.findall(r'href=["\'](/xem-phim/[^\s"\'<>]+?)["\']', res.text)
        links = list(set(links)) # Xóa trùng
        
        with open('playlist.m3u', 'w', encoding='utf-8') as f:
            f.write("#EXTM3U\n")
            count = 0
            for l in links[:15]: # Cào 15 phim mới nhất
                full_url = base_url + l
                print(f"Đang bẻ khóa phim {count+1}...")
                
                video = get_hidden_video(full_url, scraper)
                if video:
                    # Ghi vào file M3U, MonPlayer sẽ tự hiểu đây là video dù đuôi là .svg
                    f.write(f"#EXTINF:-1, Phim Moi {count+1}\n{video}\n")
                    count += 1
                    print(f"  => Đã tóm được link SVG biến hình!")
                time.sleep(2)
        
        print(f"--- Hoàn thành! Thu được {count} phim 'biến hình' ---")
    except Exception as e:
        print(f"Lỗi: {e}")

if __name__ == "__main__":
    main()
