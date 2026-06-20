<template>
  <a-layout style="height: 100vh">
    <a-layout-sider width="232" collapsible :collapsed="collapsed" @collapse="onCollapse" breakpoint="xl">
      <div class="logo-wrap">
        <div class="logo-icon">
          <a-icon type="icon-graph" :size="22" />
        </div>
        <div v-show="!collapsed" class="logo-text">
          <div class="logo-title">Orchestrator</div>
          <div class="logo-subtitle">任务编排引擎</div>
        </div>
      </div>
      <a-menu
        :selected-keys="selectedKeys"
        :open-keys="openKeys"
        @menu-item-click="handleClick"
        style="width: 100%; border: none"
      >
        <a-menu-item key="/dashboard">
          <template #icon><a-icon type="icon-dashboard" /></template>
          概览中心
        </a-menu-item>
        <a-menu-item key="/workflows">
          <template #icon><a-icon type="icon-graph" /></template>
          DAG任务编排
        </a-menu-item>
        <a-menu-item key="/executions">
          <template #icon><a-icon type="icon-play-circle" /></template>
          执行监控中心
        </a-menu-item>
      </a-menu>
      <div class="sider-footer" v-show="!collapsed">
        <div class="engine-status">
          <span class="status-dot"></span>
          <span>引擎运行正常</span>
        </div>
        <div class="version">v1.0.0</div>
      </div>
    </a-layout-sider>
    <a-layout>
      <a-layout-header class="layout-header">
        <div class="header-left">
          <a-breadcrumb>
            <a-breadcrumb-item v-for="(item, idx) in breadcrumbs" :key="idx">
              {{ item }}
            </a-breadcrumb-item>
          </a-breadcrumb>
        </div>
        <div class="header-right">
          <div class="time-display">{{ currentTime }}</div>
          <a-tooltip content="刷新">
            <a-button type="outline" :icon="'icon-refresh'" @click="handleRefresh" class="header-btn" />
          </a-tooltip>
          <a-avatar :size="34" style="background: linear-gradient(135deg, #165DFF, #0FC6C2)">
            <template #icon><a-icon type="icon-user" /></template>
          </a-avatar>
        </div>
      </a-layout-header>
      <a-layout-content class="layout-content scrollbar-dark">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </a-layout-content>
    </a-layout>
  </a-layout>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'

const collapsed = ref(false)
const openKeys = ref([])
const route = useRoute()
const router = useRouter()
const currentTime = ref('')

const selectedKeys = computed(() => {
  if (route.path.startsWith('/workflows/editor')) return ['/workflows']
  if (route.path.startsWith('/executions/')) return ['/executions']
  return [route.path]
})

const breadcrumbs = computed(() => {
  const map = {
    '/dashboard': ['概览中心'],
    '/workflows': ['任务编排'],
    '/workflows/editor': ['任务编排', 'DAG编辑器'],
    '/executions': ['执行监控'],
    '/executions/:id': ['执行监控', '执行详情']
  }
  for (const key in map) {
    if (route.path.match(key.replace(':id', '\\d+')) || route.path === key) {
      return map[key]
    }
  }
  return ['首页']
})

function handleClick(key) {
  router.push(key)
}

function onCollapse(val) {
  collapsed.value = val
}

function handleRefresh() {
  window.location.reload()
}

let timer = null
function updateTime() {
  const now = new Date()
  const pad = (n) => n.toString().padStart(2, '0')
  currentTime.value = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

onMounted(() => {
  updateTime()
  timer = setInterval(updateTime, 1000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style lang="less" scoped>
.logo-wrap {
  display: flex;
  align-items: center;
  padding: 20px 18px;
  border-bottom: 1px solid var(--border-color);
  gap: 12px;

  .logo-icon {
    width: 40px;
    height: 40px;
    background: linear-gradient(135deg, #165DFF, #0FC6C2);
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    box-shadow: 0 4px 12px rgba(22, 93, 255, 0.3);
    flex-shrink: 0;
  }

  .logo-title {
    font-size: 17px;
    font-weight: 700;
    color: #fff;
    letter-spacing: 0.5px;
  }

  .logo-subtitle {
    font-size: 11px;
    color: var(--text-tertiary);
    margin-top: 2px;
  }
}

.sider-footer {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 16px;
  border-top: 1px solid var(--border-color);

  .engine-status {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 12px;
    color: var(--text-secondary);
    margin-bottom: 6px;

    .status-dot {
      width: 8px;
      height: 8px;
      background: var(--accent-success);
      border-radius: 50%;
      box-shadow: 0 0 8px var(--glow-green);
      animation: pulse 2s infinite;
    }
  }

  .version {
    font-size: 11px;
    color: var(--text-tertiary);
  }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.layout-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  height: 60px;

  .header-right {
    display: flex;
    align-items: center;
    gap: 16px;

    .time-display {
      font-family: 'Consolas', 'Monaco', monospace;
      font-size: 13px;
      color: var(--text-secondary);
      letter-spacing: 0.5px;
    }

    .header-btn {
      background: var(--bg-tertiary);
      border-color: var(--border-color);
    }
  }
}

.layout-content {
  padding: 24px 28px;
  overflow: auto;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
