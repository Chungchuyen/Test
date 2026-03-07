import requests
import time

def main():
    pages_to_scan = 50 # Quét 50 trang (~1000 phim) cho ổn định giao diện
    playlist = ["#EXTM3U"]
    
    print(f"--- Đang cấu trúc lại Giao diện Rạp Phim ---")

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
                    # Kết hợp tên tiếng Việt và tên gốc cho dễ tìm kiếm
                    full_title = f"{name} ({origin_name})"
                    
                    poster = movie.get('thumb_url', '')
                    
                    # Phân loại rõ rệt để MonPlayer tạo Menu
                    category = "Phim Mới"
                    m_type = movie.get('type', '')
                    if m_type == 'single': category = "🎬 PHIM LẺ"
                    elif m_type == 'series': category = "📽️ PHIM BỘ"
                    elif m_type == 'hoathinh': category = "🦄 HOẠT HÌNH"
                    elif m_type == 'tvshows': category = "📺 TV SHOWS"

                    episodes = d_res.get('episodes', [])
                    if episodes:
                        server_data = episodes[0].get('server_data', [])
                        if server_data:
                            # Lấy tập mới nhất
                            m3u8 = server_data[-1].get('link_m3u8')
                            if m3u8:
                                # QUAN TRỌNG: Không cho description vào EXTINF để tránh lỗi hiển thị tên
                                # MonPlayer sẽ lấy 'full_title' làm tên hiển thị chính
                                line = f'#EXTINF:-1 tvg-logo="{poster}" group-title="{category}",{full_title}\n{m3u8}'
                                playlist.append(line)
                except: continue
            
            print(f"Hoàn thành trang {page}...")
            time.sleep(0.1)
        except: continue

    with open('playlist.m3u', 'w', encoding='utf-8') as f:
        f.write("\n".join(playlist))
    
    print(f"--- ĐÃ XONG! Sếp hãy mở MonPlayer để hưởng thụ ---")

if __name__ == "__main__":
    main()
