<!-- Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ -->
<script setup>
import { ref, watch, onBeforeUnmount } from 'vue'
import { getMyTasks } from '../../api/wms'
import { scanMatches } from '../../api/taskQueue.mjs'

const value=ref(''), rows=ref([]), readClosed=ref(false), busy=ref(false)
const notice=ref(''), field=ref()
let epoch=0
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function invalidate(){
  epoch++
  rows.value=[]
  notice.value=''
  busy.value=false
}
watch([value,readClosed],invalidate,{flush:'sync'})
onBeforeUnmount(invalidate)
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function lookup(){
  if (busy.value || !value.value.trim())return
  const id=++epoch
  busy.value=true
  notice.value=''
  rows.value=[]
  try{
    const list=await getMyTasks()
    if(id!==epoch)return
    rows.value=scanMatches(list,value.value,readClosed.value)
    notice.value=rows.value.length?'匹配 '+rows.value.length+' 项，请核对库位和批号':'没有匹配的个人任务'
  }catch(e){
    if(id===epoch)notice.value=e.response?.data?.message||'读取任务失败，请重试'
  }finally{ if(id===epoch)busy.value=false }
}
</script>
<template>
  <main class="lookup">
    <h1>扫码查任务</h1>
    <form @submit.prevent="lookup">
      <label for="barcode">任务号、商品编码、批号或库位</label>
      <div><input autofocus autocomplete="off" type="search" v-model="value" inputmode="text" maxlength="120" id="barcode" ref="field" placeholder="扫码枪输入，或手动填写">
        <button type="submit" :disabled="busy||!value.trim()">{{busy?'查询中…':'查询'}}</button>
      </div>
      <label><input v-model="readClosed" type="checkbox"> 包含已完工任务</label>
    </form>
    <p role="status">{{notice}}</p>
    <router-link v-for="t in rows" :key="t.id" class="task-card"
      :to="{path:'/work/tasks',query:{task:String(t.id)}}">
      <small>{{t.taskNo}}　{{ t.assignee }}</small>
      <h2>{{t.productName}} · {{t.skuCode}}</h2>
      <p>{{t.batchNo || '无批号'}}　{{t.completedQty}} / {{t.plannedQty}}</p>
      <p>{{t.sourceLocation||'—'}} → {{t.targetLocation||'原库位'}}</p>
    </router-link>
    <button type="button" class="reset" @click="value='';field.focus()">清空并继续扫码</button>
  </main>
</template>
<style scoped>
.lookup{padding:16px 14px 80px;color:#162b42}.lookup h1{font-size:20px}
.lookup form,.lookup .task-card{display:block;background:white;padding:15px;border:1px solid #dae1eb;overflow-wrap:anywhere}
.lookup form div{display:flex;margin:9px 0;gap:6px}
.lookup input[type=search]{flex:1;min-width:0;border:1px solid #92a6bc;padding:9px;font:inherit}
.lookup button{padding:9px 14px;color:white;background:#1463c2;border:1px solid #1463c2;min-height:42px}
.lookup .task-card{color:inherit;margin:8px 0;text-decoration:none}
.lookup h2{font-size:16px}
.lookup button:disabled{opacity:.6}
.lookup .reset{width:100%;background:white;color:#174b89}
</style>
