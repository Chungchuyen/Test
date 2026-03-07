import requests
import time

def main():
    # Tăng số trang lên để hốt thêm nhiều phim
    pages_to_scan = 60 
    playlist = ["#EXTM3U"]
    
    print(f"--- Đang tối ưu lại giao diện MonPlayer ---")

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
                    
                    # Tên phim gọn gàng
                    name = movie.get('name', '')
                    origin_name = movie.get('origin_name', '')
                    full_title = f"{name} ({origin_name})"
                    
                    poster = movie.get('thumb_url', '')
                    
                    # Phân loại để hiện Menu bên trái
                    category = "Phim Mới"
                    m_type = movie.get('type', '')
                    if m_type == 'single': category = "Phim Lẻ"
                    elif m_type == 'series': category = "Phim Bộ"
                    elif m_type == 'hoathinh': category = "Hoạt Hình"

                    episodes = d_res.get('episodes', [])
                    if episodes:
                        server_data = episodes[0].get('server_data', [])
                        if server_data:
                            m3u8 = server_data[-1].get('link_m3u8')
                            if m3u8:
                                # TUYỆT CHIÊU: Xóa bỏ thẻ description để ép app hiện tên phim
                                # MonPlayer sẽ lấy phần sau dấu phẩy làm tên hiển thị
                                line = f'#EXTINF:-1 tvg-logo="{poster}" group-title="{category}",{full_title}\n{m3u8}'
                                playlist.append(line)
                except: continue
            print(f"Xong trang {page}...")
        except: continue

    with open('playlist.m3u', 'w', encoding='utf-8') as f:
        f.write("\n".join(playlist))
    
    print(f"--- ĐÃ FIX XONG! Sếp hãy cập nhật lại MonPlayer ---")

if __name__ == "__main__":
    main()
