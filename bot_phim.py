import requests
import time

def main():
    # Quét 40 trang để đảm bảo tốc độ và số lượng phim (khoảng 800 phim)
    pages_to_scan = 2 
    playlist = ["#EXTM3U"]
    
    print(f"--- Đang thực hiện 'Chiến dịch Sạch Giao diện' ---")

    for page in range(1, pages_to_scan + 1):
        try:
            api_url = f"https://ophim1.com/danh-sach/phim-moi-cap-nhat?page={page}"
            data = requests.get(api_url, timeout=15).json()
            items = data.get('items', [])
            if not items: break

            for item in items:
                try:
                    slug = item.get('slug')
                    d_res = requests.get(f"https://ophim1.com/phim/{slug}", timeout=10).json()
                    movie = d_res.get('movie', {})
                    
                    name = movie.get('name', '')
                    origin_name = movie.get('origin_name', '')
                    poster = movie.get('thumb_url', '')
                    
                    # Giới thiệu phim (Cắt ngắn để tránh nặng file)
                    summary = movie.get('content', '').replace('\n', ' ').replace('"', "'")[:250]
                    
                    category = "🎬 PHIM LẺ"
                    if movie.get('type') == 'series': category = "📽️ PHIM BỘ"
                    elif movie.get('type') == 'hoathinh': category = "🦄 HOẠT HÌNH"

                    episodes_list = d_res.get('episodes', [])
                    if episodes_list:
                        server_data = episodes_list[0].get('server_data', [])
                        
                        for ep in server_data:
                            ep_name = ep.get('name')
                            m3u8 = ep.get('link_m3u8')
                            if not m3u8: continue
                            
                            # Tên hiển thị cực gọn: Tên phim - Tập
                            display_name = f"{name} - Tập {ep_name}"
                            
                            # CHIÊU CUỐI: Đổi description thành x-description hoặc info
                            # Điều này ép MonPlayer không được hiện nó ra danh sách chính
                            line = f'#EXTINF:-1 tvg-logo="{poster}" group-title="{category}" info="{summary}",{display_name}\n{m3u8}'
                            playlist.append(line)
                except: continue
            print(f"Xử lý xong trang {page}...")
        except: continue

    with open('playlist.m3u', 'w', encoding='utf-8') as f:
        f.write("\n".join(playlist))
    
    print(f"--- ĐÃ HOÀN TẤT: GIAO DIỆN CHUẨN POSTER + TÊN PHIM ---")

if __name__ == "__main__":
    main()
