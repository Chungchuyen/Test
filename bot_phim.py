import cloudscraper
from bs4 import BeautifulSoup
import re
import time

def get_m3u8(url, scraper):
    try:
        # Bước này là để "đánh hơi" link video thật
        r = scraper.get(url)
        # Regex này sẽ tìm chuỗi bắt đầu bằng http và kết thúc bằng .m3u8
        match = re.search(r'https?://[^\s"\'<>]+?\.m3u8[^\s"\'<>]*', r.text)
        return match.group(0) if match else None
    except:
        return None

def main():
    scraper = cloudscraper.create_scraper()
    base_url = "https://phimmoichill.you" # Sửa domain nếu web đổi link
    
    # Lấy trang chủ
    response = scraper.get(base_url)
    soup = BeautifulSoup(response.text, 'html.parser')
    
    # Tìm các thẻ chứa phim (Sửa class 'item' nếu web đổi giao diện)
    movies = soup.find_all('div', class_='item') 
    
    with open('playlist.m3u', 'w', encoding='utf-8') as f:
        f.write("#EXTM3U\n")
        for m in movies[:15]: # Cào 15 phim mới nhất để tránh bị khóa IP
            title = m.find('h3').text.strip()
            link = m.find('a')['href']
            if not link.startswith('http'): link = base_url + link
            
            print(f"Đang soi: {title}")
            m3u8 = get_m3u8(link, scraper)
            
            if m3u8:
                f.write(f"#EXTINF:-1, {title}\n{m3u8}\n")
            time.sleep(2) # Nghỉ 2s cho lịch sự

if __name__ == "__main__":
    main()
