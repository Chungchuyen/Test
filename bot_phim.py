import cloudscraper
from bs4 import BeautifulSoup
import re
import time

def get_subnhanh_video(url, scraper):
    try:
        # Vào trang chi tiết phim
        r = scraper.get(url, timeout=15)
        # Trang này thường giấu link trong các đoạn Script hoặc iframe
        # 1. Tìm trực tiếp .m3u8
        match = re.search(r'(https?://[^\s"\'<>]+?\.m3u8[^\s"\'<> ]*)', r.text)
        if match: return match.group(1)
        
        # 2. Tìm trong biến player hoặc file
        match_js = re.search(r'["\']?(file|link|source)["\']?\s*:\s*["\'](https?://[^"\']+)["\']', r.text)
        if match_js: return match_js.group(2)
        
        return None
    except:
        return None

def main():
    # Giả lập Android để lách các bộ lọc cơ bản
    scraper = cloudscraper.create_scraper(browser={'browser': 'chrome', 'platform': 'android', 'desktop': False})
    
    # Domain chính xác sếp cung cấp
    base_url = "https://subnhanhd.live" 
    
    print(f"--- Đang đổ bộ vào SubNhanhD: {base_url} ---")
    try:
        response = scraper.get(base_url)
        soup = BeautifulSoup(response.text, 'html.parser')
        
        # Tìm các link phim (thường nằm trong thẻ a có href chứa /phim/ hoặc tên phim)
        # Trang này thường dùng class 'item' cho mỗi bộ phim
        items = soup.find_all('a', href=re.compile(r'/[^/]+-\d+/')) # Tìm link có ID số ở cuối
        
        if not items:
            # Dự phòng nếu regex trên không ra, lấy mọi link <a> trong div class movie-item hoặc tương đương
            items = soup.find_all('a', href=True)

        with open('playlist.m3u', 'w', encoding='utf-8') as f:
            f.write("#EXTM3U\n")
            count = 0
            seen_urls = set()
            
            for a in items:
                if count >= 20: break
                
                href = a.get('href')
                if not href or href == '/' or 'javascript' in href: continue
                if not href.startswith('http'): href = base_url + href
                
                # Chỉ lấy link phim, bỏ qua các link chuyên mục/trang chủ
                if href in seen_urls or base_url == href.strip('/'): continue
                
                # Lấy tên phim từ title hoặc text
                title = a.get('title') or a.text.strip()
                if len(title) < 3: continue # Bỏ qua các text rác như "Xem", "HD"
                
                print(f"Đang 'sniff' phim: {title}")
                video_link = get_subnhanh_video(href, scraper)
                
                if video_link:
                    f.write(f"#EXTINF:-1, {title}\n{video_link}\n")
                    count += 1
                    seen_urls.add(href)
                    print(f"  => [OK] Đã tóm được link video!")
                
                time.sleep(1.5)

        print(f"--- Hoàn thành! Đã thu hoạch {count} phim từ SubNhanhD ---")
        
    except Exception as e:
        print(f"Lỗi: {e}")

if __name__ == "__main__":
    main()
