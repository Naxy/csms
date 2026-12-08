<template>
  <el-container class="layout-container">
    <!-- 侧边栏 -->
    <el-aside width="220px" class="aside">
      <div class="logo">
        <el-icon size="24"><ChatDotRound /></el-icon>
        <span>CSMS 客服系统</span>
      </div>
      <el-menu
        :default-active="$route.path"
        router
        background-color="#1a1a2e"
        text-color="#c5c8ce"
        active-text-color="#409eff"
      >
        <el-menu-item index="/orders">
          <el-icon><List /></el-icon>
          <span>订单管理</span>
        </el-menu-item>
        <el-menu-item index="/tickets">
          <el-icon><Tickets /></el-icon>
          <span>工单管理</span>
        </el-menu-item>
        <el-menu-item index="/chat/sessions">
          <el-icon><ChatLineRound /></el-icon>
          <span>会话管理</span>
        </el-menu-item>
        <el-divider style="border-color:#333;margin:8px 0"/>
        <el-menu-item @click="openUserChat">
          <el-icon><User /></el-icon>
          <span>模拟用户聊天</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <!-- 主内容 -->
    <el-container>
      <el-header class="header">
        <span class="page-title">{{ $route.meta.title }}</span>
        <el-tag type="success" size="small">后台管理</el-tag>
      </el-header>
      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
function openUserChat() {
  window.open('/user-chat', '_blank')
}
</script>

<style scoped>
.layout-container { height: 100vh; }
.aside {
  background: #1a1a2e;
  display: flex;
  flex-direction: column;
}
.logo {
  height: 60px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 20px;
  color: #fff;
  font-size: 16px;
  font-weight: bold;
  border-bottom: 1px solid #333;
}
.header {
  background: #fff;
  border-bottom: 1px solid #eee;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}
.page-title { font-size: 16px; font-weight: 600; }
.main-content { background: #f5f7fa; padding: 20px; overflow-y: auto; }
</style>
