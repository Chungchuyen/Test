import requests
import time

def main():
    pages_to_scan = 40 
    playlist = ["#EXTM3U"]
    
    print(f"--- Đang cấu trúc lại rạp phim chuẩn VOD ---")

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
                    # Đưa giới thiệu vào thẻ metadata chuẩn
                    summary = movie.get('content', '').replace('\n', ' ').replace('"', "'")[:300]
                    
                    category = "Phim Lẻ"
                    if movie.get('type') == 'series': category = "Phim Bộ"
                    elif movie.get('type') == 'hoathinh': category = "Hoạt Hình"

                    episodes_list = d_res.get('episodes', [])
                    if episodes_list:
                        server_data = episodes_list[0].get('server_data', [])
                        
                        # VÒNG LẶP TẠO TẬP PHIM (Cho phép chọn tập)
                        for ep in server_data:
                            ep_name = ep.get('name')
                            m3u8 = ep.get('link_m3u8')
                            if not m3u8: continue
                            
                            # Hiển thị Tên phim + Tập để sếp chọn
                            display_name = f"{name} - Tập {ep_name}"
                            
                            # Thẻ metadata cực chuẩn để hiện bảng thông tin
                            line = f'#EXTINF:-1 tvg-logo="{poster}" group-title="{category}" description="{summary}",{display_name}\n{m3u8}'
                            playlist.append(line)
                except: continue
            print(f"Xong trang {page}...")
        except: continue

    with open('playlist.m3u', 'w', encoding='utf-8') as f:
        f.write("\n".join(playlist))
    
    print(f"--- HỆ THỐNG ĐÃ SẴN SÀNG: PHÂN TẬP & GIỚI THIỆU ---")

if __name__ == "__main__":
    main()
