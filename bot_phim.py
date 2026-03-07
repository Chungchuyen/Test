import requests
import json
import time

def main():
    # Nguồn API mở dành cho các nhà phát triển app phim
    api_url = "https://ophim1.com/danh-sach/phim-moi-cap-nhat?page=1"
    
    print(f"--- Đang truy quét kho phim từ API mở ---")
    try:
        response = requests.get(api_url, timeout=15)
        data = response.json()
        
        items = data.get('items', [])
        print(f"Tìm thấy {len(items)} phim mới nhất từ hệ thống.")

        with open('playlist.m3u', 'w', encoding='utf-8') as f:
            f.write("#EXTM3U\n")
            count = 0
            
            for item in items[:20]: # Lấy 20 phim mới nhất
                slug = item.get('slug')
                title = item.get('name')
                
                # Lấy link chi tiết để tìm link m3u8
                detail_url = f"https://ophim1.com/phim/{slug}"
                detail_res = requests.get(detail_url).json()
                
                # OPhim để link m3u8 trong mục episodes
                episodes = detail_res.get('episodes', [])
                if episodes:
                    # Lấy tập mới nhất (thường là server đầu tiên, tập đầu tiên)
                    server_data = episodes[0].get('server_data', [])
                    if server_data:
                        m3u8_link = server_data[-1].get('link_m3u8') # Lấy tập mới nhất của server đó
                        
                        if m3u8_link:
                            f.write(f"#EXTINF:-1, {title}\n{m3u8_link}\n")
                            count += 1
                            print(f"  => [OK] Đã hốt: {title}")
                
                time.sleep(0.5) # API này rất nhanh, không cần đợi lâu

        print(f"--- THÀNH CÔNG RỰC RỠ: Đã lưu {count} phim vào playlist.m3u ---")
        
    except Exception as e:
        print(f"Lỗi: {e}")

if __name__ == "__main__":
    main()
