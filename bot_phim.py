import requests
import time

def main():
    try:
        init_url = "https://ophim1.com/danh-sach/phim-moi-cap-nhat?page=1"
        res_raw = requests.get(init_url, timeout=10).json()
        
        # SỬA LỖI 'params': Kiểm tra xem params có tồn tại không
        if 'params' in res_raw and 'pagination' in res_raw['params']:
            total_pages = res_raw['params']['pagination']['totalPages']
        else:
            total_pages = 30 # Nếu không thấy, mặc định lấy 30 trang (~600 phim)
            
        total_pages = min(total_pages, 50) # Giới hạn 50 trang để tránh quá tải GitHub
        
        playlist = ["#EXTM3U x-tvg-url=\"\""]
        print(f"--- Đang bắt đầu cào {total_pages} trang ---")

        for page in range(1, total_pages + 1):
            try:
                api_url = f"https://ophim1.com/danh-sach/phim-moi-cap-nhat?page={page}"
                data = requests.get(api_url, timeout=15).json()
                
                items = data.get('items', [])
                for item in items:
                    try:
                        slug = item.get('slug')
                        d_res = requests.get(f"https://ophim1.com/phim/{slug}", timeout=10).json()
                        
                        # Kiểm tra dữ liệu movie có tồn tại không
                        if 'movie' not in d_res: continue
                        movie = d_res['movie']
                        
                        title = movie.get('name', 'Phim không tên')
                        poster = movie.get('thumb_url', '')
                        # Xử lý nội dung tóm tắt để không bị lỗi định dạng M3U
                        summary = movie.get('content', '').replace('\n', ' ').replace('"', "'")[:200] + "..."
                        
                        category = "Phim Mới"
                        if movie.get('type') == 'single': category = "Phim Lẻ"
                        elif movie.get('type') == 'series': category = "Phim Bộ"
                        
                        episodes = d_res.get('episodes', [])
                        if episodes and len(episodes) > 0:
                            server_data = episodes[0].get('server_data', [])
                            if server_data:
                                m3u8 = server_data[-1].get('link_m3u8')
                                if m3u8:
                                    line = f'#EXTINF:-1 tvg-logo="{poster}" group-title="{category}" description="{summary}", {title}\n{m3u8}'
                                    playlist.append(line)
                    except: continue
                print(f"Xong trang {page}")
                time.sleep(0.1) # Nghỉ cực ngắn để tránh nghẽn
            except: continue

        with open('playlist.m3u', 'w', encoding='utf-8') as f:
            f.write("\n".join(playlist))
        print(f"--- THÀNH CÔNG: Đã hốt được {len(playlist)-1} phim! ---")
        
    except Exception as e:
        print(f"Lỗi hệ thống: {e}")

if __name__ == "__main__":
    main()
