<!-- Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ -->
<script setup>
import { computed, onMounted, ref } from 'vue'
import { getDashboard } from '../api/wms'
import { useRouter } from 'vue-router'
import { reportCsv as csvEncode } from '../api/reports.mjs'

defineProps({ report: Boolean })
const router=useRouter()
const today=()=>new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Shanghai'}).format(new Date())
const selected=ref(today()), snapshot=ref(null), loading=ref(false), error=ref('')
const search=ref(''), onlyAlerts=ref(false)
const demo=import.meta.env.VITE_DEMO_MODE==='true'
const display=x=>x==null?'—':Number(x).toLocaleString('zh-CN')
const rate=x=>x==null?'—':x+'%'
const roster=computed(() => (snapshot.value?.roster||[]).filter(x =>
  (!onlyAlerts.value || x.overdue+x.exceptions+x.dueSoon>0) &&
  (x.name+' '+x.warehouse).toLowerCase().includes(search.value.trim().toLowerCase())))
const totals=computed(() => {
  const result={waiting:0,working:0,exceptions:0,overdue:0,dueSoon:0,closed:0,punctual:0}
  for(const row of roster.value)for(const key of Object.keys(result)) result[key]+=row[key]
  return result
})
const periods=computed(()=> (snapshot.value?.throughput||[]).filter(row=>row.inbound>0||row.outbound>0))
const rowsOf = row => [row.warehouse,row.name,row.waiting,row.working,row.exceptions,row.overdue,row.dueSoon,row.closed,row.punctual,
  row.closed?rate(Math.round(row.punctual*10000/row.closed)/100):'—']
const titles=['仓库','执行人','待领取','作业中','异常','逾期未完','半小时内到期','当日完工','其中准时','完工准时率']
const dateTime=stamp=>stamp.slice(0,19).replace('T',' ')

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function load(){
  if(loading.value)return
  if(!selected.value){error.value='请选择业务日期';snapshot.value=null;return}
  error.value=''
  loading.value=true
  snapshot.value=null
  search.value=''
  onlyAlerts.value=false
  try{
    if(demo)throw new Error('在线报表需要连接业务库。展示模式下请查看样例任务。')
    const result=await getDashboard(selected.value)
    if(!Array.isArray(result.roster))throw new Error('报表接口版本不一致，请先更新后端。')
    snapshot.value=result
  }catch(e){error.value=e.response?.data?.message||e.message||'报表暂不可用'}
  finally{loading.value=false}
}

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function saveCsv(){
  if(!snapshot.value)return
  const s=snapshot.value
  const body=[
    ['业务日期',s.businessDate,'仓库',s.warehouse,'刷新时间',dateTime(s.generatedAt)],
    ['已筛选人员数',roster.value.length,'筛选条件',search.value,'仅异常或临期',onlyAlerts.value?'是':'否'],
    ['现场状态为刷新时点；完工数据按业务日期统计'],titles,...roster.value.map(rowsOf),[],
    ['全仓时段','预约单已收数量','截单波次已拣数量'],
    ...s.throughput.map(hour=>[hour.hour,hour.inbound,hour.outbound]),[],
    ['全仓库存单位','可用','已分配','逾期仍有货的台账行'],
    ...s.stock.map(stock=>[stock.unit,stock.available,stock.allocated,stock.expiredRows]),[],
    ['全仓已占用库位',s.occupied,'总库位',s.locations,'占用率',rate(s.stats.occupancyRate)]
  ]
  const a=document.createElement('a')
  a.href=URL.createObjectURL(new Blob([csvEncode(body)],{type:'text/csv;charset=utf-8'}))
  a.download='WMS-'+s.businessDate+'.csv'
  a.click()
  setTimeout(()=>URL.revokeObjectURL(a.href),2500)
}
onMounted(load)
</script>
<template>
  <section class="wh-snapshot">
    <div class="wh-title">
      <h1>{{report?'作业绩效报表':'仓库运营总览'}}</h1>
      <label>业务日期 <input v-model="selected" type="date" :disabled="loading" min="2000-01-01" :max="today()" @change="load"></label>
      <button class="btn" :disabled="loading" @click="load">刷新</button>
      <button class="btn" :disabled="!snapshot" @click="saveCsv">导出报表 CSV</button>
      <router-link class="btn primary" to="/admin/tasks">任务调度</router-link>
    </div>
    <p role="status" v-if="loading||error">{{loading?'读取仓内记录…':error}}</p>
    <template v-if="snapshot">
      <p>{{snapshot.warehouse}} · {{ dateTime(snapshot.generatedAt) }} 更新 · 入库按预约日、出库按截单日归集当前进度，不代表实际过账时间。</p>
      <dl class="snap-stats">
        <div><dt>预约单已收</dt><dd>{{display(snapshot.stats.todayInbound)}}</dd></div>
        <div><dt>截单波次已拣</dt><dd>{{display(snapshot.stats.todayOutbound)}}</dd></div>
        <div><dt>当前待领取</dt><dd>{{display(snapshot.stats.pendingTasks)}}</dd></div>
        <div><dt>当前异常</dt><dd>{{display(snapshot.stats.exceptionTasks)}}</dd></div>
        <div><dt>已完任务准时率</dt><dd>{{rate(snapshot.stats.onTimeRate)}}</dd></div>
        <div><dt>库位占用率</dt><dd>{{rate(snapshot.stats.occupancyRate)}}</dd></div>
      </dl>
      <section class="wh-panel">
        <div class="wh-title">
          <h2>作业分布</h2>
          <input v-model.trim="search" type="search" placeholder="仓库或执行人" maxlength="50" aria-label="按仓库或执行人过滤">
          <label><input v-model="onlyAlerts" type="checkbox"> 仅异常、逾期或临期</label>
          <button class="btn" @click="search='';onlyAlerts=false">重置</button>
        </div>
        <p>当前筛选：完工 {{totals.closed}} · 准时 {{totals.punctual}} · 逾期未完 {{totals.overdue}} · 半小时内到期 {{totals.dueSoon}}</p>
        <div class="wh-scroll">
          <table>
            <thead><tr><th v-for="name in titles" :key="name">{{name}}</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="item in roster" :key="JSON.stringify([item.warehouse,item.name])">
                <td v-for="(value,k) in rowsOf(item)" :key="k" :class="{warn:k>=4&&k<=6&&value>0}">{{value}}</td>
                <td><button class="wh-link" @click="router.push({path:'/admin/tasks',query:{owner:item.name,site:item.warehouse}})">查看任务</button></td>
              </tr>
              <tr v-if="!roster.length"><td colspan="11">当前没有符合条件的记录</td></tr>
            </tbody>
          </table>
        </div>
        <p>待领取、作业中、异常、逾期均为当前状态；完工和准时按所选日期的完成时间统计，逾期与异常可能重叠。未完工时不计算准时率。</p>
      </section>
      <div class="wh-detail">
        <section class="wh-panel"><h2>业务日期时段</h2>
          <table><thead><tr><th>小时</th><th>预约单已收</th><th>截单波次已拣</th></tr></thead>
            <tbody><tr v-for="point in periods" :key="point.hour"><td>{{point.hour}}</td><td>{{display(point.inbound)}}</td><td>{{display(point.outbound)}}</td></tr>
            <tr v-if="!periods.length"><td colspan="3">所选日期无相应数量</td></tr></tbody>
          </table>
        </section>
        <section class="wh-panel"><h2>在库明细</h2>
          <p>使用库位 {{display(snapshot.occupied)}} / {{display(snapshot.locations)}} · 不同计量单位不混算</p>
          <table><thead><tr><th>单位</th><th>可用</th><th>已分配</th><th>过期台账行</th></tr></thead>
            <tbody><tr v-for="item in snapshot.stock" :key="item.unit"><td>{{item.unit}}</td><td>{{display(item.available)}}</td><td>{{display(item.allocated)}}</td><td :class="{warn:item.expiredRows>0}">{{item.expiredRows}}</td></tr>
            <tr v-if="!snapshot.stock.length"><td colspan="4">暂无在库台账</td></tr></tbody>
          </table>
          <p>缺少实际盘点差异，暂不计算账实准确率。</p>
        </section>
      </div>
      <section class="wh-panel"><h2>待复核事项 · {{snapshot.warnings.length}}</h2>
        <p v-if="!snapshot.warnings.length">当前没有异常、逾期、临期或过期库存。</p>
        <ul><li v-for="w in snapshot.warnings" :key="w.title+w.detail"><b :class="{warn:w.level==='HIGH'}">{{w.title}}</b>　{{w.detail}}</li></ul>
      </section>
    </template>
  </section>
</template>
<style scoped>
.wh-snapshot{color:#162c42;font-size:14px}
.wh-title{display:flex;flex-wrap:wrap;align-items:center;gap:10px}
.wh-title :is(h1,h2){margin-right:auto}
.wh-snapshot h1{font-size:20px;margin-block:4px}
.wh-snapshot h2{font-size:16px;margin-block:8px}
.wh-snapshot input:not([type=checkbox]){font:inherit;border:1px solid #c4cfdb;padding:6px 10px;background:white;color:inherit;max-width:100%;min-height:33px}
.wh-snapshot p{color:#5b6d81;font-size:13px;line-height:1.55;margin:10px 0}
.snap-stats{background:white;border:1px solid #dce2ea;display:grid;grid-template-columns:repeat(6,1fr);margin-bottom:14px}
.snap-stats div{padding:16px;border-right:1px solid #e4eaf1}
.snap-stats dt{color:#54697f}
.snap-stats dd{font-size:23px;font-weight:600;margin:6px 0 0}
.wh-panel{border:1px solid #dce2ea;background:white;padding:14px;margin-bottom:14px;min-width:0}
.wh-detail{display:grid;grid-template-columns:1fr 1fr;gap:14px}
.wh-scroll{max-height:435px;overflow:auto}
.wh-snapshot table{width:100%;white-space:nowrap;border-spacing:0;line-height:1.6}
.wh-snapshot td,.wh-snapshot th{border-bottom:1px solid #e1e7ef;padding:10px 12px;text-align:right}
.wh-snapshot th{background:#f3f6fa;position:sticky;top:0;font-weight:500;z-index:1}
.wh-snapshot tr:hover{background:#f6f9ff}
.wh-snapshot :is(td,th):first-child,.wh-snapshot :is(td,th):nth-child(2){text-align:left}
.wh-snapshot li{border-top:1px solid #e4eaf1;line-height:2.6;overflow-wrap:anywhere}
.wh-snapshot ul{list-style:none;padding:0;margin:0}
.wh-link{cursor:pointer;color:#1465be;font:inherit;background:none;border:none;padding:0}
.warn{color:#b63625}
@media(max-width:1160px){.snap-stats{grid-template-columns:repeat(3,1fr)}.wh-detail{grid-template-columns:1fr}}
@media(max-width:640px){.snap-stats{grid-template-columns:repeat(2,1fr)}.wh-panel{overflow-x:auto}}
</style>
