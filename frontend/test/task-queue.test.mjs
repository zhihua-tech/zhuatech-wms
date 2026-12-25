/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
import test from 'node:test'
import assert from 'node:assert/strict'
import {groupQueue,scanMatches} from '../src/api/taskQueue.mjs'
import {reportCsv} from '../src/api/reports.mjs'
const task={id:1,taskNo:'WT-001',skuCode:'M02',batchNo:'B01',status:'WAITING',priority:'NORMAL',
  sourceLocation:'A03',targetLocation:'B03',dueAt:'2026-12-01T16:30:00'}
const now=Date.parse(task.dueAt)
test('等于时限未逾期，完工不催办',()=>{
  assert.equal(groupQueue([task],now).late.size,0)
  assert.equal(groupQueue([task],now+1).late.size,1)
  assert.equal(groupQueue([{...task,status:'COMPLETED'}],now+1).late.size,0)
})
test('扫码枪输入清理，全角半角匹配，单据不重复',()=>{
  const row={...task,skuCode:'AB',sourceLocation:'AB'}
  assert.deepEqual(scanMatches([row],' ＡＢ '),[row])
  for(const code of ['a','M','',null,'  ','a'.repeat(121),'\u0000AB']){
    assert.equal(scanMatches([row],code).length,0)
  }
})
test('同批多张任务默认排除完成项，不自动选择',()=>{
  const settled={...task,id:2,status:'COMPLETED'}
  const extra={...task,id:3,status:'IN_PROGRESS'}
  const rows=[task,settled,extra]
  assert.deepEqual(scanMatches(rows,'b01'),[task,extra])
  assert.equal(scanMatches(rows,'b01',true).length,3)
})
test('优先显示异常和逾期，保留原始列表',()=>{
  const jobs=[task,{...task,priority:'URGENT',id:2},{...task,id:3,dueAt:'2026-12-01T16:03:00'},
              {...task,status:'EXCEPTION',id:4}]
  const queue=groupQueue(jobs,now)
  assert.deepEqual(queue.open.map(x=>x.id),[4,3,2,1])
  assert.deepEqual(jobs.map(x=>x.id),[1,2,3,4])
  assert.equal(queue.counts.WAITING,3)
})
test('CSV 正确转义双引号和换行，表格公式按文字写入',()=>{
  const data=reportCsv([['工, "号"\n1',' =SUM(A1)','@XX','-9','+11',null]])
  assert.equal(data[0],'\uFEFF')
  assert.ok(data.includes('"工, ""号""\n1"'))
  for (const e of [' =SUM(A1)','@XX','-9','+11'])assert.ok(data.includes("'"+e))
})
