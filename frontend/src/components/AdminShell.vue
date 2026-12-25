<!-- Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ -->
<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute(); const router = useRouter(); const auth = useAuthStore()
const now = ref(new Date())
let ticker
onMounted(() => { ticker = setInterval(() => { now.value = new Date() }, 30000) })
onUnmounted(() => clearInterval(ticker))
const dateLabel = computed(() => now.value.toLocaleString('zh-CN', {
  month:'2-digit', day:'2-digit', weekday:'short', hour:'2-digit', minute:'2-digit', hour12:false
}))
const roleName = { ADMIN:'管理员', SUPERVISOR:'仓库主管', OPERATOR:'现场操作员', VIEWER:'只读账号' }
const nav = [
  { label: '运营总览', path: '/admin/dashboard', code: 'OV' },
  { label: '入库管理', path: '/admin/inbound', code: 'IN' },
  { label: '出库管理', path: '/admin/outbound', code: 'OUT' },
  { label: '库存中心', path: '/admin/inventory', code: 'ST' },
  { label: '任务调度', path: '/admin/tasks', code: 'WK' },
  { label: '仓库建模', path: '/admin/warehouse', code: 'WH' },
  { label: '作业报表', path: '/admin/reports', code: 'RP' },
]
const current = computed(() => nav.find((item) => item.path === route.path)?.label || '仓储管理')
function logout() { auth.logout(); router.push('/login') }
</script>

<template>
  <div class="admin-shell">
    <aside class="admin-sidebar">
      <div class="admin-brand"><span class="brand-mark">ZH</span><div><strong>ZhuaTech WMS</strong><small>仓储运营管理台</small></div></div>
      <div class="warehouse-switch"><span>当前仓库</span><strong>{{ auth.user?.warehouse || '未指定' }}</strong></div>
      <nav class="admin-nav">
        <p>仓储作业</p>
        <router-link v-for="item in nav.slice(0,5)" :key="item.path" :to="item.path" :class="{ active: route.path === item.path }">
          <em>{{ item.code }}</em><span>{{ item.label }}</span>
        </router-link>
        <p>基础与分析</p>
        <router-link v-for="item in nav.slice(5)" :key="item.path" :to="item.path" :class="{ active: route.path === item.path }">
          <em>{{ item.code }}</em><span>{{ item.label }}</span>
        </router-link>
      </nav>
      <div class="sidebar-user">
        <span class="avatar">{{ auth.user?.fullName?.slice(0,1) }}</span><div><strong>{{ auth.user?.fullName }}</strong><small>{{roleName[auth.user?.role]}}</small></div><button @click="logout" title="退出登录">退出</button>
      </div>
    </aside>
    <section class="admin-stage">
      <header class="admin-topbar">
        <div><span class="crumb">仓储运营 /</span><strong>{{ current }}</strong></div>
        <div class="topbar-actions">
          <router-link v-if="route.path!=='/admin/tasks'" to="/admin/tasks">查询仓内任务</router-link>
          <span class="date-label">{{dateLabel}}</span>
        </div>
      </header>
      <main class="admin-content"><router-view /></main>
    </section>
  </div>
</template>
