const D3_CDN = "https://cdnjs.cloudflare.com/ajax/libs/d3/7.8.5/d3.min.js";

let loadingPromise = null;

/** 动态加载 D3：项目未安装 npm 包时使用 CDN */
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
      else reject(new Error("D3 加载失败"));
    };
    script.onerror = () => reject(new Error("D3 CDN 加载失败"));
    document.head.appendChild(script);
  });

  return loadingPromise;
}
