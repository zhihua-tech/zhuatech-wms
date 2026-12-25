<!-- Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn -->
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { getTasks, getMyTasks, taskWorkers, createTask, taskHistory, updateTask } from '../api/wms'
import { useRoute, useRouter } from 'vue-router'
import { watch, onUnmounted } from 'vue'
import { useAuthStore } from '../stores/auth'

const props = defineProps({ management: Boolean })
const auth = useAuthStore()
const names = { PICKING:'拣货', PUTAWAY:'上架', COUNTING:'盘点', REPLENISHMENT:'补货', RECEIVING:'收货', PACKING:'复核打包' }
const statuses = { WAITING:'待领取', IN_PROGRESS:'作业中', EXCEPTION:'异常', COMPLETED:'已完成' }
const priorities = { NORMAL:'普通', HIGH:'高', URGENT:'紧急' }
const demo = import.meta.env.VITE_DEMO_MODE === 'true'
const managing = computed(() => ['ADMIN','SUPERVISOR'].includes(auth.user?.role))
const canEdit = computed(() => !demo && (managing.value || auth.user?.role === 'OPERATOR'))
const items=ref([]), workers=ref([]), events=ref([]), dialog=ref()
const route=useRoute(),router=useRouter()
const ownerFilter = computed(() => props.management && typeof route.query.owner==='string' ? route.query.owner : '')
const siteFilter = computed(() => props.management && typeof route.query.site==='string' ? route.query.site : '')
const clock=ref(Date.now())
let tick
const active=ref(''), query=ref(''), selected=ref(null), mode=ref(''), error=ref(''), feedback=ref('')
const form=reactive({}), busy=ref(false), loading=ref(false), stale=ref(false)
const requestRef = ref('')
const priority={ URGENT:0,HIGH:1,NORMAL:2 }
const workerOptions = computed(() => workers.value.filter(person =>
  !selected.value || selected.value.warehouseName===person.warehouse))
const overdue = computed(() => items.value.filter(task => task.status !== 'COMPLETED' &&
  new Date(task.dueAt).getTime() < clock.value))
const visible = computed(() => {
  const search=query.value.trim().toLowerCase()
  const focusId=props.management?'':String(route.query.task||'')
  return items.value.filter(t=>(!focusId || String(t.id)===focusId) &&
    (!ownerFilter.value || (t.assignee?.trim() || '未分配')===ownerFilter.value) &&
    (!siteFilter.value || t.warehouseName===siteFilter.value) &&
    (!active.value || active.value === t.status || (active.value==="LATE" && overdue.value.includes(t))) &&
    [t.taskNo,t.productName,t.skuCode,t.batchNo,t.assignee,t.sourceLocation,t.targetLocation]
      .some(v => String(v??'').toLowerCase().includes(search)))
    .sort((a,b)=>priority[a.priority]-priority[b.priority] || a.dueAt.localeCompare(b.dueAt))
})
const actions = computed(() => {
  if (!selected.value || !canEdit.value) return []
  switch (selected.value.status) {
    case 'WAITING':return [['IN_PROGRESS','领取任务'],['EXCEPTION','上报异常']]
    case 'EXCEPTION':return [['IN_PROGRESS','恢复作业']]
    case 'IN_PROGRESS':return [['IN_PROGRESS','登记进度'],['EXCEPTION','上报异常'],['COMPLETED','确认完工']]
    default:return []
  }
})
const actionTitle=computed(()=>mode.value==='transfer'?'改派任务':mode.value==='create'?'新建任务':
  actions.value.find(([key])=>key===mode.value)?.[1]||'作业明细')
const stamp=value=>value ? value.slice(0,16).replace('T',' ') : '—'
const failure=e=>e?.response?.data?.message || e.message || '操作失败，请重试'

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function reload(){
  if(loading.value)return
  loading.value=true
  error.value=''
  try {
    items.value=await (props.management ? getTasks() : getMyTasks())
  } catch (e) {
    items.value=[]
    error.value=failure(e)
  } finally { loading.value=false }
}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function open(task, action='detail'){
  if(busy.value || dialog.value.open)return
  selected.value=task
  if (action === 'create') {
    const bytes = crypto.getRandomValues(new Uint8Array(16))
    requestRef.value = Array.from(bytes,v=>v.toString(16).padStart(2,'0')).join('')
  }
  mode.value=action
  events.value=[]
  workers.value=[]
  feedback.value=''
  stale.value=false
  Object.assign(form,{ type:'PICKING', zoneCode:'',sourceLocation:'',targetLocation:'',
    skuCode:'',productName:'',batchNo:'',plannedQty:1,assignee:'',remark:'',
    completedQty:action==='COMPLETED'?task.plannedQty:task?.completedQty??0 })
  dialog.value.showModal()
  if(!['create','transfer','detail'].includes(action))return
  busy.value=true
  try {
    if(action==='detail')events.value=await taskHistory(task.id)
    else workers.value=await taskWorkers()
  } catch(e) { feedback.value=failure(e) }
  finally { busy.value=false }
}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function submit(){
  if(busy.value || stale.value || !canEdit.value || ['detail','work'].includes(mode.value))return
  const task=selected.value
  feedback.value=''
  busy.value=true
  try {
    const values={...form}
    if(mode.value==='create'){
      const {type,zoneCode,sourceLocation,targetLocation,skuCode,productName,batchNo,plannedQty,assignee}=values
      await createTask({type,zoneCode,sourceLocation,targetLocation,skuCode,productName,batchNo,plannedQty,assignee},requestRef.value)
    }else{
      const change={expectedRevision:task.revision, completedQty:values.completedQty,
        remark:values.remark.trim(), status:mode.value==='transfer'?task.status:mode.value}
      if(mode.value==='transfer')change.assignee=values.assignee
      await updateTask(task.id,change)
    }
    const finished=actionTitle.value
    dialog.value.close()
    if(mode.value==='create'){active.value='';query.value=''}
    await reload()
    if(!error.value)error.value=finished+'已保存'
  } catch(e) {
    stale.value=e.response?.status===409
    feedback.value=failure(e)
  } finally {busy.value=false}
}
onMounted(() => {
  if (!props.management&&Object.hasOwn(statuses,route.query.state))active.value=route.query.state
  reload()
  tick=setInterval(()=>{clock.value=Date.now()},30000)
})
onUnmounted(()=>clearInterval(tick))
watch(()=>route.query,()=>{
  query.value=''
  active.value=!props.management&&Object.hasOwn(statuses,route.query.state)?route.query.state:''
})

</script>
<template>
  <main class="task-board" :class="{hand:!management}">
    <div class="task-title">
      <h1>{{ management ? '任务调度' : '我的任务' }}</h1>
      <button :disabled="loading || busy" @click="reload">刷新</button>
      <button v-if="management && managing && !demo" class="primary" @click="open(null,'create')">新建任务</button>
    </div>
    <div class="task-filter">
      <button v-if="ownerFilter||siteFilter" @click="router.replace({path:route.path,query:{}})">
        {{siteFilter}} · {{ownerFilter}}　清除报表筛选
      </button>
      <button v-if="!management && (route.query.task||route.query.state)" @click="router.replace({path:route.path,query:{}})">返回全部任务</button>
      <input v-model="query" type="search" placeholder="任务编号、商品、库位或执行人" aria-label="搜索任务" maxlength="120">
      <select v-model="active" aria-label="任务状态">
        <option value="">全部状态（{{items.length}}）</option>
        <option value="LATE">已超时（{{overdue.length}}）</option>
        <option v-for="(label,key) in statuses" :key="key" :value="key">{{label}}（{{items.filter(t=>t.status===key).length}}）</option>
      </select>
      <span>共 {{ visible.length }} 条</span><button v-if="active||query" @click="active=query=''">重置筛选</button>
    </div>
    <p v-if="demo">离线展示模式，任务不可写入。</p>
    <p role="status" v-if="error || loading || !visible.length">{{ loading ? '加载中…' : error || '无匹配任务' }}</p>
    <section v-for="t in visible" :key="t.id" class="task-record">
      <div><b>{{t.taskNo}}</b> · {{names[t.type]}} <span :class="t.status">{{statuses[t.status]}}</span>
        <small><b v-if="overdue.includes(t)" class="EXCEPTION">已超时 · </b>{{priorities[t.priority]}}优先级 · {{stamp(t.dueAt)}} 前</small></div>
      <div><strong>{{t.productName}}</strong>　{{t.skuCode}} · {{t.assignee || '未指派'}}</div>
      <div>{{t.sourceLocation || '—'}} → {{t.targetLocation || '原库位'}}　累计 {{t.completedQty}} / {{t.plannedQty}}</div>
      <div class="task-actions">
        <button @click="open(t)">查看明细</button>
        <button v-if="management && managing && !demo && t.status!=='COMPLETED'" @click="open(t,'transfer')">改派</button>
        <button v-if="canEdit && t.status!=='COMPLETED'" class="primary" @click="open(t,'work')">
          {{t.status==='WAITING'?'领取任务':t.status==='EXCEPTION'?'核实异常':'继续作业'}}
        </button>
      </div>
    </section>
    <dialog ref="dialog" aria-labelledby="task-name" @cancel="busy && $event.preventDefault()">
      <form @submit.prevent="submit">
        <div class="task-title"><h2 id="task-name">{{actionTitle}} {{selected?.taskNo}}</h2>
          <button type="button" :disabled="busy" @click="dialog.close()">关闭</button></div>
        <template v-if="mode==='create'">
          <label>任务类型<select v-model="form.type"><option v-for="(name,k) in names" :key="k" :value="k">{{name}}</option></select></label>
          <label>库区<input v-model.trim="form.zoneCode" required maxlength="20"></label>
          <label>商品编码<input v-model.trim="form.skuCode" required maxlength="40"></label>
          <label>商品名称<input v-model.trim="form.productName" required maxlength="120"></label>
          <label>批号<input v-model.trim="form.batchNo" maxlength="40"></label>
          <label>来源库位<input v-model.trim="form.sourceLocation" maxlength="30"></label>
          <label>目标库位<input v-model.trim="form.targetLocation" maxlength="30"></label>
          <label>计划数<input v-model.number="form.plannedQty" type="number" step="1" required min="1" max="2147483647"></label>
        </template>
        <template v-else-if="selected">
          <p>{{selected.skuCode}} · {{selected.productName}} · {{selected.batchNo || '未分批'}}</p>
          <p>{{selected.assignee}} · {{statuses[selected.status]}} · 已完成 {{selected.completedQty}} / {{selected.plannedQty}}</p>
          <p>库位 {{selected.sourceLocation||'—'}} → {{selected.targetLocation||'原库位'}} · {{selected.zoneCode}}</p>
          <p v-if="selected.remark">上次备注：{{selected.remark}}</p>
          <div v-if="mode==='detail'">
            <h3>任务履历</h3>
            <p v-if="busy">加载中…</p>
            <p v-else-if="!events.length && !feedback">{{demo?'展示模式不读取履历':'暂无流转记录'}}</p>
            <ol>
              <li v-for="e in events" :key="e.taskRevision">
                <b>{{statuses[e.oldStatus]||'新建'}} → {{statuses[e.newStatus]}}</b> · {{e.oldQty}} → {{e.newQty}}
                <div>{{e.oldOwner||'未分配'}} → {{e.newOwner}} · 操作人 {{e.actorName}}</div>
                <small>{{stamp(e.occurredAt)}} · 版本 {{e.taskRevision}}</small>
                <div v-if="e.note">{{e.note}}</div>
              </li>
            </ol>
          </div>
          <div v-if="mode==='work'" class="task-actions">
            <button v-for="[key,title] in actions" :key="key" type="button"
              :class="{primary:key!=='EXCEPTION'}" @click="mode=key; form.completedQty=key==='COMPLETED'?selected.plannedQty:selected.completedQty">
              {{title}}
            </button>
          </div>
          <label v-if="['IN_PROGRESS','EXCEPTION','COMPLETED'].includes(mode)">
            累计完成数
            <input type="number" v-model.number="form.completedQty" step="1" required
              :min="selected.completedQty" :max="selected.plannedQty"
              :readonly="mode==='COMPLETED'||selected.status!=='IN_PROGRESS'">
          </label>
        </template>
        <label v-if="['create','transfer'].includes(mode)">
          执行人
          <select v-model="form.assignee" required>
            <option value="" disabled>请选择执行人</option>
            <option v-for="person in workerOptions" :key="person.fullName+person.warehouse"
              :value="person.fullName" :disabled="person.fullName===selected?.assignee">{{person.fullName}} · {{person.warehouse}}</option>
          </select>
        </label>
        <template v-if="!['detail','work','create'].includes(mode)">
          <label>{{mode==='transfer'||mode==='EXCEPTION'||selected?.status==='EXCEPTION'?'处理原因（必填）':'备注'}}
            <textarea v-model="form.remark" maxlength="200" rows="3"
              :required="mode==='transfer'||mode==='EXCEPTION'||selected?.status==='EXCEPTION'"></textarea>
          </label>
        </template>
        <p v-if="feedback" role="alert">{{feedback}}</p>
        <div class="task-actions" v-if="!['work','detail'].includes(mode)">
          <button v-if="stale" type="button" @click="dialog.close();reload()">关闭并刷新</button>
          <button v-else type="submit" class="primary" :disabled="busy || !canEdit">{{busy?'保存中…':actionTitle}}</button>
        </div>
      </form>
    </dialog>
  </main>
</template>

<style scoped>
.task-board{font-size:14px;color:#182638;max-width:100%;padding:0 0 78px}
.task-board.hand{padding:16px 12px 92px}
.task-board button,.task-board input,.task-board select,.task-board textarea{font:inherit;background:#fff;color:#203650;border:1px solid #b5c3d1;border-radius:2px;min-height:34px;padding:6px 11px;max-width:100%;box-sizing:border-box}
.task-board button{cursor:pointer;white-space:nowrap}
.task-board button:hover{border-color:#1966c3}
.task-board .primary{background:#1364c8;color:#fff;border-color:#1364c8}
.task-board button:disabled{opacity:.55;cursor:not-allowed}
.task-title,.task-filter,.task-actions{display:flex;gap:8px;align-items:center;flex-wrap:wrap}
.task-title :is(h1,h2){margin:0 auto 0 0;font-size:18px;font-weight:600}
.task-filter{background:white;padding:12px;margin-top:12px;border:1px solid #dce3eb}
.task-filter input{width:300px}
.task-record{display:grid;grid-template-columns:1fr 1fr 1fr auto;align-items:center;background:white;border:1px solid #dce3eb;border-top:none;padding:14px;gap:14px;line-height:1.65;overflow-wrap:anywhere}
.task-board small{display:block;color:#58708b;font-size:12px}
.task-record span{display:inline-block;color:#185fac;font-size:13px}
.task-record .EXCEPTION,[role="alert"]{color:#bb3026}
.task-record .COMPLETED{color:#15704e}
.task-board dialog{width:min(470px,94vw);padding:20px;border:1px solid #a1b5c8;max-height:88dvh;overflow:auto;color:inherit}
.task-board dialog::backdrop{background:rgb(15 26 48 / 36%)}
.task-board dialog label{display:grid;gap:5px;margin:10px 0}
.task-board dialog li{border-top:1px solid #dce3eb;padding:10px 0;line-height:1.6;overflow-wrap:anywhere}
.task-board dialog ol{list-style:none;padding:0}
.task-board .task-actions{justify-content:flex-end;margin-top:8px}
.hand .task-record{display:block;margin:10px 0;border-top:1px solid #dce3eb}
.hand button{min-height:40px}
@media(max-width:1100px){.task-record{grid-template-columns:1fr 1fr}.task-filter input{flex:1 1 180px}}
@media(max-width:600px){.task-record{display:block}.task-actions button{flex:1}.task-board dialog{padding:14px}.task-title h1{font-size:17px}}
</style>
