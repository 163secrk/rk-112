<template>
  <div class="dashboard-page">
    <div class="stats-grid">
      <a-card class="stat-card stat-card-blue" :bordered="false">
        <div class="stat-content">
          <div class="stat-icon-wrap">
            <a-icon type="icon-graph" :size="28" />
          </div>
          <div class="stat-info">
            <div class="stat-label">DAG工作流总数</div>
            <div class="stat-value">{{ stats.totalDAGs || 0 }}</div>
          </div>
        </div>
      </a-card>
      <a-card class="stat-card stat-card-green" :bordered="false">
        <div class="stat-content">
          <div class="stat-icon-wrap">
            <a-icon type="icon-check-circle" :size="28" />
          </div>
          <div class="stat-info">
            <div class="stat-label">近期成功</div>
            <div class="stat-value">{{ stats.recentSuccessCount || 0 }}</div>
          </div>
        </div>
      </a-card>
      <a-card class="stat-card stat-card-red" :bordered="false">
        <div class="stat-content">
          <div class="stat-icon-wrap">
            <a-icon type="icon-close-circle" :size="28" />
          </div>
          <div class="stat-info">
            <div class="stat-label">近期失败</div>
            <div class="stat-value">{{ stats.recentFailedCount || 0 }}</div>
          </div>
        </div>
      </a-card>
      <a-card class="stat-card stat-card-orange" :bordered="false">
        <div class="stat-content">
          <div class="stat-icon-wrap">
            <a-icon type="icon-loading" :size="28" :spin="true" />
          </div>
          <div class="stat-info">
            <div class="stat-label">运行中任务</div>
            <div class="stat-value">{{ stats.runningCount || 0 }}</div>
          </div>
        </div>
      </a-card>
    </div>

    <div class="content-grid">
      <a-card :bordered="false" class="main-card">
        <template #title>
          <div class="card-title">
            <a-icon type="icon-clock-circle" :size="18" />
            <span>最近执行记录</span>
          </div>
        </template>
        <a-table
          :data="recentExecutions"
          :pagination="false"
          :bordered="false"
          size="small"
          :loading="loading"
        >
          <template #columns>
            <a-table-column title="ID" data-index="id" width="80" />
            <a-table-column title="DAG名称" data-index="dagName">
              <template #cell="{ record }">
                <span class="dag-name">{{ record.dagName }}</span>
              </template>
            </a-table-column>
            <a-table-column title="状态" data-index="status" width="120">
              <template #cell="{ record }">
                <a-tag :color="getStatusColor(record.status)">
                  {{ getStatusLabel(record.status) }}
                </a-tag>
              </template>
            </a-table-column>
            <a-table-column title="触发方式" data-index="triggerType" width="100" />
            <a-table-column title="创建时间" data-index="createdAt" width="180" />
            <a-table-column title="耗时" width="100">
              <template #cell="{ record }">
                {{ formatDuration(record.startTime, record.endTime) }}
              </template>
            </a-table-column>
            <a-table-column title="操作" width="100">
              <template #cell="{ record }">
                <a-link @click="goToDetail(record.id)">详情</a-link>
              </template>
            </a-table-column>
          </template>
        </a-table>
      </a-card>

      <a-card :bordered="false" class="side-card">
        <template #title>
          <div class="card-title">
            <a-icon type="icon-database" :size="18" />
            <span>引擎状态</span>
          </div>
        </template>
        <div class="engine-status-list">
          <div class="engine-item">
            <span class="item-label">活跃执行</span>
            <span class="item-value">{{ engineStats.activeExecutions || 0 }}</span>
          </div>
          <div class="engine-item">
            <span class="item-label">工作流总数</span>
            <span class="item-value">{{ engineStats.totalDAGs || 0 }}</span>
          </div>
          <div class="engine-item">
            <span class="item-label">历史执行</span>
            <span class="item-value">{{ engineStats.totalExecutions || 0 }}</span>
          </div>
        </div>

        <a-divider style="margin: 16px 0" />

        <div class="quick-actions">
          <div class="section-title">快捷操作</div>
          <a-button type="primary" long :icon="'icon-plus'" @click="goToNewWorkflow" style="margin-bottom: 12px">
            新建工作流
          </a-button>
          <a-button type="outline" long :icon="'icon-play-circle'" @click="goToExecutions">
            查看执行监控
          </a-button>
        </div>
      </a-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getDashboardStats } from '@/api/dashboard'

const router = useRouter()
const loading = ref(false)
const stats = ref({})
const engineStats = ref({})
const recentExecutions = ref([])

function getStatusColor(status) {
  const map = {
    PENDING: '#FF7D00',
    RUNNING: '#165DFF',
    SUCCESS: '#00B42A',
    PARTIAL_SUCCESS: '#FF7D00',
    FAILED: '#F53F3F',
    CANCELLED: '#86909C'
  }
  return map[status] || '#86909C'
}

function getStatusLabel(status) {
  const map = {
    PENDING: '等待中',
    RUNNING: '运行中',
    SUCCESS: '成功',
    PARTIAL_SUCCESS: '部分成功',
    FAILED: '失败',
    CANCELLED: '已取消'
  }
  return map[status] || status
}

function formatDuration(start, end) {
  if (!start) return '-'
  const s = new Date(start).getTime()
  const e = end ? new Date(end).getTime() : Date.now()
  const diff = Math.floor((e - s) / 1000)
  if (diff < 60) return diff + 's'
  if (diff < 3600) return Math.floor(diff / 60) + 'm ' + (diff % 60) + 's'
  return Math.floor(diff / 3600) + 'h ' + Math.floor((diff % 3600) / 60) + 'm'
}

function goToDetail(id) {
  router.push(`/executions/${id}`)
}

function goToNewWorkflow() {
  router.push('/workflows/editor')
}

function goToExecutions() {
  router.push('/executions')
}

async function loadData() {
  loading.value = true
  try {
    const data = await getDashboardStats()
    stats.value = data
    engineStats.value = data.engineStats || {}
    recentExecutions.value = data.recentExecutions || []
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style lang="less" scoped>
.dashboard-page {
  .stats-grid {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 20px;
    margin-bottom: 20px;
  }

  .stat-card {
    border-radius: 12px;
    overflow: hidden;
    position: relative;

    &::before {
      content: '';
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      height: 3px;
    }

    &.stat-card-blue::before { background: linear-gradient(90deg, #165DFF, #0FC6C2); }
    &.stat-card-green::before { background: linear-gradient(90deg, #00B42A, #14C9C9); }
    &.stat-card-red::before { background: linear-gradient(90deg, #F53F3F, #FF7D00); }
    &.stat-card-orange::before { background: linear-gradient(90deg, #FF7D00, #FF9A2E); }
  }

  .stat-content {
    display: flex;
    align-items: center;
    gap: 16px;
  }

  .stat-icon-wrap {
    width: 56px;
    height: 56px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;

    .stat-card-blue & { background: linear-gradient(135deg, rgba(22, 93, 255, 0.3), rgba(22, 93, 255, 0.1)); color: #165DFF; }
    .stat-card-green & { background: linear-gradient(135deg, rgba(0, 180, 42, 0.3), rgba(0, 180, 42, 0.1)); color: #00B42A; }
    .stat-card-red & { background: linear-gradient(135deg, rgba(245, 63, 63, 0.3), rgba(245, 63, 63, 0.1)); color: #F53F3F; }
    .stat-card-orange & { background: linear-gradient(135deg, rgba(255, 125, 0, 0.3), rgba(255, 125, 0, 0.1)); color: #FF7D00; }
  }

  .stat-label {
    font-size: 13px;
    color: var(--text-secondary);
    margin-bottom: 4px;
  }

  .stat-value {
    font-size: 28px;
    font-weight: 700;
    color: var(--text-primary);
    letter-spacing: 1px;
  }

  .content-grid {
    display: grid;
    grid-template-columns: 1fr 360px;
    gap: 20px;
  }

  .main-card, .side-card {
    border-radius: 12px;
  }

  .card-title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-weight: 600;
    color: var(--text-primary);
  }

  .dag-name {
    color: var(--accent-primary);
    font-weight: 500;
  }

  .engine-status-list {
    .engine-item {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 10px 0;

      .item-label {
        font-size: 13px;
        color: var(--text-secondary);
      }

      .item-value {
        font-size: 18px;
        font-weight: 600;
        color: var(--text-primary);
      }
    }
  }

  .section-title {
    font-size: 13px;
    color: var(--text-secondary);
    margin-bottom: 12px;
  }
}

@media (max-width: 1200px) {
  .dashboard-page {
    .stats-grid {
      grid-template-columns: repeat(2, 1fr);
    }
    .content-grid {
      grid-template-columns: 1fr;
    }
  }
}
</style>
