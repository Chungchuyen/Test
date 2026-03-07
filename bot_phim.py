import cloudscraper
from bs4 import BeautifulSoup
import re
import time

def get_m3u8(url, scraper):
    try:
        # Giả lập thêm User-Agent xịn để tránh bị soi
        r = scraper.get(url, timeout=10)
        # Tìm link m3u8 trong source
        match = re.search(r'https?://[^\s"\'<>]+?\.m3u8[^\s"\'<>]*', r.text)
        return match.group(0) if match else None
    except:
        return None

def main():
    # Khởi tạo scraper với cấu hình giả lập trình duyệt Desktop
    scraper = cloudscraper.create_scraper(browser={'browser': 'chrome', 'platform': 'windows', 'desktop': True})
    base_url = "https://phimmoichill.you" 
    
    print(f"--- Đang kết nối tới: {base_url} ---")
    try:
        response = scraper.get(base_url, timeout=15)
        print(f"Trạng thái phản hồi (Status): {response.status_code}")
        
        if response.status_code != 200:
            print("Lỗi: Bị web chặn IP rồi sếp ơi!")
            return

        soup = BeautifulSoup(response.text, 'html.parser')
        
        # Cập nhật: Phimmoichill thường dùng thẻ <a> có class 'item' hoặc nằm trong 'list-films'
        movies = soup.find_all('a', href=re.compile(r'/xem-phim|/phim-'))
        
        print(f"Tìm thấy {len(movies)} đường dẫn phim nghi vấn.")

        with open('playlist.m3u', 'w', encoding='utf-8') as f:
            f.write("#EXTM3U\n")
            count = 0
            # Dùng set để tránh cào trùng 1 phim nhiều lần
            seen_links = set()
            
            for m in movies:
                if count >= 20: break
                
                link = m.get('href')
                if not link or link in seen_links: continue
                if not link.startswith('http'): link = base_url + link
                
                # Lấy tên phim từ thuộc tính title hoặc text
                title = m.get('title') or m.text.strip()
                if not title: title = f"Phim {count+1}"
                
                print(f"Đang soi link m3u8 cho: {title}")
                m3u8 = get_m3u8(link, scraper)
                
                if m3u8:
                    f.write(f"#EXTINF:-1, {title}\n{m3u8}\n")
                    count += 1
                    seen_links.add(link)
                
                time.sleep(2) # Nghỉ để tránh bị quét

        print(f"--- Hoàn thành! Đã lưu {count} phim vào playlist.m3u ---")

    except Exception as e:
        print(f"Lỗi hệ thống: {e}")

if __name__ == "__main__":
    main()
