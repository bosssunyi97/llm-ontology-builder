/**
 * 前端 SM4 工具（迁移适配占位）。
 *
 * 后端 `Sm4Util` 当前也是透传实现（encode/decode 不改变内容），
 * 为保证 "数据源管理" 模块可编译可运行，这里保持一致：直接返回原文。
 *
 * 如果后续后端切回真实 SM4，这里再替换为对应的加密实现即可。
 */

export function encryptedCode(plain) {
  return plain;
}

export function decryptedCode(cipher) {
  return cipher;
}
