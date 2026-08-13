const D3_CDN = "https://cdnjs.cloudflare.com/ajax/libs/d3/7.8.5/d3.min.js";

let loadingPromise = null;

/** ��̬���� D3����Ŀδ��װ npm ��ʱʹ�� CDN�� */
export function loadD3() {
  if (typeof window !== "undefined" && window.d3) {
    return Promise.resolve(window.d3);
  }
  if (loadingPromise) return loadingPromise;

  loadingPromise = new Promise((resolve, reject) => {
    const script = document.createElement("script");
    script.src = D3_CDN;
    script.async = true;
    script.onload = () => {
      if (window.d3) resolve(window.d3);
      else reject(new Error("D3 ����ʧ��"));
    };
    script.onerror = () => reject(new Error("D3 CDN ����ʧ��"));
    document.head.appendChild(script);
  });

  return loadingPromise;
}
