<!-- Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ -->
<script setup>
import {useAuthStore} from '../../stores/auth'
import {useRouter} from 'vue-router'
const auth=useAuthStore(), router=useRouter()
const roles={ADMIN:'管理员', SUPERVISOR:'仓库主管', OPERATOR:'操作员', VIEWER:'只读'}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function logout(){
  auth.logout()
  router.replace('/login')
}
</script>
<template>
  <section class="worker-profile">
    <h1>个人信息</h1>
    <dl>
      <dt>账号</dt><dd>{{auth.user?.username}}</dd>
      <dt>姓名</dt><dd>{{auth.user?.fullName}}</dd>
      <dt>仓库</dt><dd>{{auth.user?.warehouse}}</dd>
      <dt>角色</dt><dd>{{roles[auth.user?.role]}}</dd>
    </dl>
    <router-link to="/work/tasks">查看我的任务</router-link>
    <button @click="logout">退出登录</button>
  </section>
</template>
<style scoped>
.worker-profile{padding:16px}
.worker-profile h1{font-size:19px}
.worker-profile dl{padding:16px;line-height:2.8;background:white;display:grid;grid-template-columns:72px 1fr}
.worker-profile dd{margin:0;text-align:right;word-break:break-all}
.worker-profile a,.worker-profile button{display:block;box-sizing:border-box;padding:12px 0;margin:10px 0;color:#1a4e8d;border:1px solid #cad6e0;background:#fff;font-size:15px;width:100%;text-align:center}
</style>
