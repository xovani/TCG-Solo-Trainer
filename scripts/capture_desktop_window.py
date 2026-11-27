"""Capture only the specified Solo Trainer HWND, including when another app is in front."""
import ctypes,sys
from ctypes import wintypes as w
from PIL import Image
from pathlib import Path
hwnd=int(sys.argv[1]);target=Path(sys.argv[2])
u=ctypes.windll.user32;g=ctypes.windll.gdi32
buf=ctypes.create_unicode_buffer(512);u.GetWindowTextW(hwnd,buf,512)
if not buf.value.startswith('Pokémon TCG Solo Trainer Desktop'):
 assert len(sys.argv)>3, 'Not a Solo Trainer window'
 owner=int(sys.argv[3]);title=ctypes.create_unicode_buffer(512);u.GetWindowTextW(owner,title,512)
 assert title.value.startswith('Pokémon TCG Solo Trainer Desktop')
 a=w.DWORD();b=w.DWORD();u.GetWindowThreadProcessId(hwnd,ctypes.byref(a));u.GetWindowThreadProcessId(owner,ctypes.byref(b))
 assert a.value and a.value==b.value, 'Dialog must belong to the same Solo Trainer process'
u.GetWindowDC.argtypes=[w.HWND];u.GetWindowDC.restype=w.HDC
u.GetWindowRect.argtypes=[w.HWND,ctypes.POINTER(w.RECT)]
u.PrintWindow.argtypes=[w.HWND,w.HDC,w.UINT];u.ReleaseDC.argtypes=[w.HWND,w.HDC]
g.CreateCompatibleDC.argtypes=[w.HDC];g.CreateCompatibleDC.restype=w.HDC
g.CreateCompatibleBitmap.argtypes=[w.HDC,ctypes.c_int,ctypes.c_int];g.CreateCompatibleBitmap.restype=w.HBITMAP
g.SelectObject.argtypes=[w.HDC,w.HANDLE];g.SelectObject.restype=w.HANDLE
g.GetDIBits.argtypes=[w.HDC,w.HBITMAP,w.UINT,w.UINT,ctypes.c_void_p,ctypes.c_void_p,w.UINT]
g.DeleteObject.argtypes=[w.HANDLE];g.DeleteDC.argtypes=[w.HDC]
rect=w.RECT();assert u.GetWindowRect(hwnd,ctypes.byref(rect))
width=rect.right-rect.left;height=rect.bottom-rect.top
assert 100<width<10000 and 100<height<10000
src=u.GetWindowDC(hwnd);dc=g.CreateCompatibleDC(src);bitmap=g.CreateCompatibleBitmap(src,width,height);prior=g.SelectObject(dc,bitmap)
try:
 assert u.PrintWindow(hwnd,dc,2)
 class Header(ctypes.Structure):_fields_=[('size',w.DWORD),('width',w.LONG),('height',w.LONG),('planes',w.WORD),('bits',w.WORD),('compression',w.DWORD),('imageSize',w.DWORD),('xp',w.LONG),('yp',w.LONG),('used',w.DWORD),('important',w.DWORD)]
 h=Header();h.size=ctypes.sizeof(Header);h.width=width;h.height=-height;h.planes=1;h.bits=32
 pixels=ctypes.create_string_buffer(width*height*4);assert g.GetDIBits(dc,bitmap,0,height,pixels,ctypes.byref(h),0)
 target.parent.mkdir(parents=True,exist_ok=True)
 Image.frombuffer('RGB',(width,height),pixels,'raw','BGRX',0,1).save(target)
 print(str(target))
finally:
 g.SelectObject(dc,prior);g.DeleteObject(bitmap);g.DeleteDC(dc);u.ReleaseDC(hwnd,src)
