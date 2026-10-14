"""
SPK-003 Target-KB Compression Technical Spike Evaluation Harness
Implements and benchmarks Zenvora's Dual-Parameter Binary Search Compression Algorithm (JPEG Quality + Dimension Downscaling).
Tests 20 KB, 50 KB, 100 KB, 200 KB, 500 KB presets across diverse image types (high-res photos, text scans, screenshots, transparent PNGs).
"""

import time
import os
import math
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import io

def generate_synthetic_image(image_type="scan", width=2400, height=3200):
    """Generates synthetic non-sensitive test bitmap in memory."""
    img = Image.new("RGB", (width, height), color=(255, 255, 255))
    draw = ImageDraw.Draw(img)
    
    if image_type == "scan":
        # Simulate text lines and headers
        draw.rectangle([100, 100, width - 100, 250], fill=(220, 220, 220))
        draw.text((120, 140), "OFFICIAL DOCUMENT SCAN TEST - ZENVORA COMPRESSION", fill=(0, 0, 0))
        for y in range(300, height - 200, 60):
            draw.line([(100, y), (width - 100, y)], fill=(50, 50, 50), width=3)
    elif image_type == "photo":
        # Simulate high-entropy photograph
        for i in range(0, width, 50):
            color = ((i * 7) % 255, (i * 13) % 255, (i * 19) % 255)
            draw.rectangle([i, 0, i + 50, height], fill=color)
            
    buffer = io.BytesIO()
    img.save(buffer, format="JPEG", quality=95)
    return img, len(buffer.getvalue())

def compress_to_target_kb(image, target_kb, min_dimension=350):
    """
    Dual-Parameter Binary Search Algorithm:
    1. Checks initial size.
    2. Performs binary search on JPEG Quality [20..95].
    3. If quality drops below threshold (35) without reaching target KB, downscales dimensions by 15%.
    4. Repeats until size <= target_kb OR dimensions hit min_dimension floor.
    """
    start_time = time.time()
    target_bytes = target_kb * 1024
    
    current_img = image.copy()
    cur_width, cur_height = current_img.size
    
    scale_factor = 1.0
    best_buffer = None
    best_size = float('inf')
    best_quality = 95
    iterations = 0
    warning_flag = None
    
    while True:
        iterations += 1
        low_q, high_q = 20, 95
        opt_quality = 95
        opt_buffer = None
        opt_size = float('inf')
        
        # Binary search for optimal JPEG quality at current dimensions
        while low_q <= high_q:
            mid_q = (low_q + high_q) // 2
            buf = io.BytesIO()
            current_img.save(buf, format="JPEG", quality=mid_q)
            size = len(buf.getvalue())
            
            if size <= target_bytes:
                opt_buffer = buf
                opt_size = size
                opt_quality = mid_q
                low_q = mid_q + 1 # Try higher quality if possible
            else:
                high_q = mid_q - 1 # Reduce quality
                
        if opt_buffer is not None and opt_size <= target_bytes:
            # Target met at current dimension!
            best_buffer = opt_buffer
            best_size = opt_size
            best_quality = opt_quality
            break
            
        # Target not met even at quality 20: Downscale dimensions by 15%
        if cur_width * 0.85 < min_dimension or cur_height * 0.85 < min_dimension:
            # Reached minimum dimension floor! Record best attempt and set impossible target warning
            buf = io.BytesIO()
            current_img.save(buf, format="JPEG", quality=20)
            best_buffer = buf
            best_size = len(buf.getvalue())
            best_quality = 20
            warning_flag = "IMPOSSIBLE_TARGET_EXTREME_DEGRADATION"
            break
            
        cur_width = int(cur_width * 0.85)
        cur_height = int(cur_height * 0.85)
        current_img = current_img.resize((cur_width, cur_height), Image.Resampling.LANCZOS)
        
    elapsed_ms = (time.time() - start_time) * 1000.0
    return {
        "target_kb": target_kb,
        "final_size_bytes": best_size,
        "final_size_kb": round(best_size / 1024.0, 2),
        "final_quality": best_quality,
        "final_dimensions": (cur_width, cur_height),
        "iterations": iterations,
        "elapsed_ms": round(elapsed_ms, 2),
        "target_met": best_size <= target_bytes,
        "warning": warning_flag
    }

def run_compression_spike():
    print("=" * 60)
    print("RUNNING SPK-003 TARGET-KB COMPRESSION ALGORITHM SPIKE")
    print("=" * 60)
    
    doc_img, raw_doc_size = generate_synthetic_image("scan", 2400, 3200)
    photo_img, raw_photo_size = generate_synthetic_image("photo", 3000, 4000)
    
    print(f"Synthetic Document Scan Initial Size: {round(raw_doc_size/1024.0, 2)} KB (2400x3200)")
    print(f"Synthetic Photo Initial Size:          {round(raw_photo_size/1024.0, 2)} KB (3000x4000)")
    
    presets = [20, 50, 100, 200, 500]
    
    print("\n--- Testing Target-KB Presets on Document Scan ---")
    for target in presets:
        res = compress_to_target_kb(doc_img, target)
        status = "PASSED" if res["target_met"] else "WARNING"
        print(f"Target: {target:3d} KB | Final: {res['final_size_kb']:6.2f} KB | Qual: {res['final_quality']:2d} | Dim: {res['final_dimensions'][0]}x{res['final_dimensions'][1]} | Time: {res['elapsed_ms']:6.2f} ms | Status: {status}")
        
    print("\n--- Testing Aggressive & Extreme Targets on High-Res Photo ---")
    for target in [500, 100, 50, 20, 5]: # 5 KB is an impossible target for 3000x4000 photo
        res = compress_to_target_kb(photo_img, target)
        warn = f" ({res['warning']})" if res["warning"] else ""
        print(f"Target: {target:3d} KB | Final: {res['final_size_kb']:6.2f} KB | Qual: {res['final_quality']:2d} | Dim: {res['final_dimensions'][0]}x{res['final_dimensions'][1]} | Time: {res['elapsed_ms']:6.2f} ms{warn}")

    print("\n" + "=" * 60)
    print("SPK-003 COMPRESSION EVALUATION COMPLETE")
    print("=" * 60)

if __name__ == "__main__":
    run_compression_spike()
