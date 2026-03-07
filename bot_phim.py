import cloudscraper
from bs4 import BeautifulSoup
import re
import time
import base64

def get_m3u8(url, scraper):
    try:
        r = scraper.get(url, timeout=15)
        html = r.text
        
        # CÁCH 1: Tìm link .m3u8 trực tiếp (Regex chuẩn hơn)
        match = re.search(r'(https?://[^\s"\'<>]+?\.m3u8[^\s"\'<> ]*)', html)
        if match: return match.group(1)
        
        # CÁCH 2: Tìm link bị mã hóa Base64 (Nhiều web phim hay dùng trò này)
        # Tìm các chuỗi trông giống Base64 kết thúc bằng m3u8
        b64_matches = re.findall(r'["\']([A-Za-z0-9+/=]{30,})["\']', html)
        for b in b64_matches:
            try:
                decoded = base64.b64decode(b).decode('utf-8')
                if '.m3u8' in decoded:
                    return re.search(r'(https?://[^\s"\'<>]+?\.m3u8[^\s"\'<> ]*)', decoded).group(1)
            except: continue
            
        return None
    except:
        return None

def main():
    # Giả lập trình duyệt cực giống người thật
    scraper = cloudscraper.create_scraper(
        browser={'browser': 'chrome', 'platform': 'windows', 'desktop': True}
    )
    base_url = "https://phimmoichill.you" 
    
    print(f"--- Đang tấn công: {base_url} ---")
    response = scraper.get(base_url)
    soup = BeautifulSoup(response.text, 'html.parser')
    
    # Lấy toàn bộ link có chữ 'xem-phim'
    links = soup.find_all('a', href=re.compile(r'/xem-phim|/phim-'))
    
    with open('playlist.m3u', 'w', encoding='utf-8') as f:
        f.write("#EXTM3U\n")
        count = 0
        seen = set()
        
        for l in links:
            if count >= 10: break # Thử với 10 phim trước
            href = l.get('href')
            if not href or href in seen: continue
            full_url = href if href.startswith('http') else base_url + href
            
            title = l.get('title') or l.text.strip() or f"Phim {count+1}"
            print(f"Đang bẻ khóa: {title}")
            
            m3u8 = get_m3u8(full_url, scraper)
            if m3u8:
                f.write(f"#EXTINF:-1, {title}\n{m3u8}\n")
                count += 1
                seen.add(href)
                print(f"--- THÀNH CÔNG: Đã hốt được link!")
            else:
                print(f"--- THẤT BẠI: Link này cứng quá!")
            
            time.sleep(3) # Nghỉ lâu hơn tí cho chắc

    print(f"--- KẾT THÚC: Thu hoạch được {count} phim ---")

if __name__ == "__main__":
    main()
