import requests
import time

def main():
    try:
        init_url = "https://ophim1.com/danh-sach/phim-moi-cap-nhat?page=1"
        res = requests.get(init_url, timeout=10).json()
        total_pages = min(res['params']['pagination']['totalPages'], 20) # Thử 20 trang trước
        
        playlist = ["#EXTM3U x-tvg-url=\"\""]
        print(f"--- Đang cào {total_pages} trang ---")

        for page in range(1, total_pages + 1):
            try:
                api_url = f"https://ophim1.com/danh-sach/phim-moi-cap-nhat?page={page}"
                data = requests.get(api_url, timeout=15).json()
                
                for item in data.get('items', []):
                    try:
                        slug = item.get('slug')
                        d_res = requests.get(f"https://ophim1.com/phim/{slug}", timeout=10).json()
                        movie = d_res.get('movie', {})
                        
                        title = movie.get('name', 'Phim không tên')
                        poster = movie.get('thumb_url', '')
                        summary = movie.get('content', '').replace('\n', ' ').replace('"', "'")
                        
                        category = "Phim Mới"
                        if movie.get('type') == 'single': category = "Phim Lẻ"
                        elif movie.get('type') == 'series': category = "Phim Bộ"
                        
                        episodes = d_res.get('episodes', [])
                        if episodes:
                            server_data = episodes[0].get('server_data', [])
                            if server_data:
                                m3u8 = server_data[-1].get('link_m3u8')
                                if m3u8:
                                    line = f'#EXTINF:-1 tvg-logo="{poster}" group-title="{category}" description="{summary}", {title}\n{m3u8}'
                                    playlist.append(line)
                    except:
                        continue # Lỗi phim này thì bỏ qua phim khác
                print(f"Xong trang {page}")
            except:
                continue # Lỗi trang này thì qua trang sau

        with open('playlist.m3u', 'w', encoding='utf-8') as f:
            f.write("\n".join(playlist))
        print("--- Xong! ---")
    except Exception as e:
        print(f"Lỗi tổng: {e}")

if __name__ == "__main__":
    main()
