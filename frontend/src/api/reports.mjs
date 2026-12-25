/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function reportCsv(rows) {
  const escape = value => {
    const raw = String(value ?? '')
    const safe = /^[=+@-]/.test(raw.trimStart()) || /^[\r\t\n]/.test(raw) ? "'" + raw : raw
    return '"' + safe.replaceAll('"', '""') + '"'
  }
  return '\uFEFF'+rows.map(row=>row.map(escape).join(',')).join('\r\n')+'\r\n'
}
