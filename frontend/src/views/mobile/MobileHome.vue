<!-- Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ -->
<script setup>
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { useAuthStore } from '../../stores/auth'
import { getMyTasks } from '../../api/wms'
import { groupQueue } from '../../api/taskQueue.mjs'
const auth = useAuthStore()
const jobs=ref([]), busy=ref(false), stamp=ref(''), error=ref(''), now=ref(Date.now())
const overview=computed(()=>groupQueue(jobs.value,now.value))
const priorityNames={NORMAL:'普通',HIGH:'高',URGENT:'紧急'}
const states={WAITING:'待领取',IN_PROGRESS:'作业中',EXCEPTION:'异常'}
let clock
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function refresh(){
  if(busy.value)return
  busy.value=true
  error.value=''
  try {
    jobs.value=await getMyTasks()
    now.value=Date.now()
    stamp.value=new Date().toLocaleTimeString('zh-CN',{hour:'2-digit',minute:'2-digit'})
  } catch (err) {
    jobs.value=[]
    error.value=err.response?.data?.message || '未能获取任务，请稍后刷新'
  } finally {busy.value=false}
}
onMounted(()=>{
  refresh()
  clock=setInterval(()=>{ now.value=Date.now() },30000)
})
onUnmounted(()=>clearInterval(clock))
</script>
<template>
  <div>
    <header class="mobile-header">
      <div class="mobile-header-row">
        <div class="warehouse-name">
          <div><strong>{{auth.user?.warehouse || '未指定仓库'}}</strong><small>{{auth.user?.fullName}} · {{auth.user?.username}}</small></div>
        </div>
        <button class="header-action" :disabled="busy" @click="refresh">刷新</button>
      </div>
      <div class="shift-summary">
        <div><p>未完成任务</p><h1>{{error||busy?'—':overview.open.length}} 项</h1></div>
        <span v-if="stamp&&!error">{{stamp}} 更新</span>
      </div>
    </header>
    <main class="mobile-content">
      <p v-if="error||busy" role="status">{{error||'正在读取任务…'}}</p>
      <div v-else class="quick-grid">
        <router-link v-for="[key,label] in [['WAITING','待领取'],['IN_PROGRESS','作业中'],['EXCEPTION','异常']]" :key="key"
          :to="{path:'/work/tasks',query:{state:key}}" class="quick-item">
          <b>{{ overview.counts[key] }}</b><small>{{label}}</small>
        </router-link>
      </div>
      <router-link class="find-code" to="/work/scan">扫码查找任务 <b>›</b></router-link>
      <div class="head"><h2>优先处理</h2><router-link to="/work/tasks">全部任务 →</router-link></div>
      <p v-if="!error&&!busy&&!overview.open.length">暂无待处理任务</p>
      <router-link v-for="item in overview.open.slice(0,5)" :key="item.id" class="task-card focus-row"
        :to="{path:'/work/tasks',query:{task:String(item.id)}}">
        <div>{{item.taskNo}} · {{states[item.status]}} <strong v-if="overview.late.has(item.id)">已超期</strong></div>
        <h3>{{item.productName}}</h3>
        <p>{{item.skuCode}} · {{item.completedQty}} / {{item.plannedQty}}</p>
        <p>{{priorityNames[item.priority]}}优先级　{{item.dueAt.slice(0,16).replace('T',' ')}} 前</p>
      </router-link>
    </main>
  </div>
</template>
<style scoped>
.quick-item,.focus-row{display:block;color:#132942;padding:14px;line-height:1.5;text-decoration:none}
.quick-item b{display:block;font-size:22px}
.quick-item small{font-size:14px}
.focus-row strong{color:#b03725;font-size:13px}
.focus-row p{margin:6px 0 0;color:#4a6076}
.focus-row h3{font-weight:600;margin-bottom:0}
.head,.find-code{display:flex;align-items:center;justify-content:space-between}
.find-code{margin-top:14px;background:#115db9;padding:12px;color:white;font-size:16px}
.head h2{font-size:17px;margin:24px 0 12px}
</style>
