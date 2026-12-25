/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function groupQueue(tasks,now=Date.now()) {
  const counts={ WAITING:0, IN_PROGRESS:0, EXCEPTION:0 }
  const rank={URGENT:0,HIGH:1,NORMAL:2}
  const open=tasks.filter(t => Object.hasOwn(counts,t.status))
  const late=new Set()
  for(const t of open){
    counts[t.status]++
    if(new Date(t.dueAt).getTime()<now) late.add(t.id)
  }
  const order=t=>t.status==='EXCEPTION'?0:late.has(t.id)?1:2
  open.sort((a,b)=>order(a)-order(b) || rank[a.priority]-rank[b.priority] || a.dueAt.localeCompare(b.dueAt))
  return {counts,late,open}
}

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function scanMatches(tasks, code, includeCompleted = false){
  const clean=v=>String(v??'').normalize('NFKC').trim().toUpperCase()
  const term = clean(code)
  if(!term || term.length>120 || /[\x00-\x1f\x7f]/u.test(term))return []
  return tasks.filter(t=>(includeCompleted || t.status!=='COMPLETED') &&
    [t.taskNo,t.skuCode,t.batchNo,t.sourceLocation,t.targetLocation].some(v=>clean(v)===term))
}
