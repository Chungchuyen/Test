import cloudscraper
import re
import time

def main():
    # Giả lập trình duyệt cực xịn để lách bộ lọc
    scraper = cloudscraper.create_scraper(browser={'browser': 'chrome', 'platform': 'android', 'desktop': False})
    base_url = "https://subnhanhd.live" 
    
    print(f"--- Đang dùng chiêu 'Đột kích API' vào SubNhanhD ---")
    try:
        # Bước 1: Lấy trang chủ để tìm các ID phim
        res = scraper.get(base_url)
        # Tìm các link có dạng: /phim/ten-phim-12345/ (Số ở cuối là ID quan trọng)
        movie_ids = re.findall(r'/phim/[^/]+-(\d+)/', res.text)
        movie_ids = list(set(movie_ids)) # Lọc trùng

        with open('playlist.m3u', 'w', encoding='utf-8') as f:
            f.write("#EXTM3U\n")
            count = 0
            
            for m_id in movie_ids[:15]: # Thử 15 phim mới nhất
                # Bước 2: THỬ NGHIỆM - Tấn công vào server phát video (SubNhanh thường dùng server này)
                # Chúng ta sẽ giả lập link Player của nó
                player_url = f"https://subnhanhd.live/v/{m_id}" 
                
                print(f"Đang bẻ khóa phim ID: {m_id}")
                
                # Bước 3: Soi link m3u8 trong Player
                p_res = scraper.get(player_url)
                
                # Tìm link .m3u8 hoặc các biến chứa link video
                video_url = re.search(r'(https?://[^\s"\'<>]+?\.m3u8[^\s"\'<> ]*)', p_res.text)
                
                if video_url:
                    final_link = video_url.group(1)
                    f.write(f"#EXTINF:-1, Phim Moi {m_id}\n{final_link}\n")
                    count += 1
                    print(f"  => [THÀNH CÔNG] Đã hốt được phim!")
                else:
                    # Nếu không tìm thấy m3u8, thử tìm link iframe giấu kín
                    iframe = re.search(r'iframe.+src=["\'](https?://[^"\']+)["\']', p_res.text)
                    if iframe:
                        f.write(f"#EXTINF:-1, Phim Moi {m_id}\n{iframe.group(1)}\n")
                        count += 1
                        print(f"  => [TẠM ỔN] Đã hốt được link Iframe!")

                time.sleep(1.5)

        print(f"--- KẾT THÚC: Thu hoạch được {count} phim ---")
        
    except Exception as e:
        print(f"Lỗi: {e}")

if __name__ == "__main__":
    main()
