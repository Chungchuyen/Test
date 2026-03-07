import requests
import json
import time

def main():
    # Lấy tổng số trang để hốt trọn kho
    init_url = "https://ophim1.com/danh-sach/phim-moi-cap-nhat?page=1"
    res = requests.get(init_url).json()
    total_pages = min(res['params']['pagination']['totalPages'], 50) # Thử 50 trang trước cho nhanh
    
    # Header chuẩn cho M3U Plus (hỗ trợ Poster và Group)
    playlist = ["#EXTM3U x-tvg-url=\"\""]
    
    print(f"--- Đang xây dựng 'Netflix cá nhân' với {total_pages} trang ---")

    for page in range(1, total_pages + 1):
        api_url = f"https://ophim1.com/danh-sach/phim-moi-cap-nhat?page={page}"
        try:
            data = requests.get(api_url, timeout=15).json()
            for item in data.get('items', []):
                slug = item.get('slug')
                # Lấy chi tiết để có Poster và Nội dung
                d_res = requests.get(f"https://ophim1.com/phim/{slug}").json()
                movie = d_res.get('movie', {})
                
                title = movie.get('name')
                poster = movie.get('thumb_url') # Link ảnh bìa
                summary = movie.get('content', '').replace('\n', ' ') # Nội dung phim
                
                # Phân loại: Phim lẻ / Phim bộ / Hoạt hình...
                category = "Phim Mới"
                if movie.get('type') == 'single': category = "Phim Lẻ"
                elif movie.get('type') == 'series': category = "Phim Bộ"
                elif movie.get('type') == 'hoathinh': category = "Hoạt Hình"

                episodes = d_res.get('episodes', [])
                if episodes:
                    server_data = episodes[0].get('server_data', [])
                    if server_data:
                        m3u8 = server_data[-1].get('link_m3u8')
                        if m3u8:
                            # Cấu trúc nâng cao để hiện ảnh bìa và tóm tắt
                            line = f'#EXTINF:-1 tvg-logo="{poster}" group-title="{category}" description="{summary}", {title}\n{m3u8}'
                            playlist.append(line)
            print(f"Xong trang {page}...")
        except: continue

    with open('playlist.m3u', 'w', encoding='utf-8') as f:
        f.write("\n".join(playlist))
    print("--- HOÀN THÀNH 'NETFLIX' CỦA SẾP! ---")

if __name__ == "__main__":
    main()
