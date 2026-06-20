<template>
  <div class="execution-detail-page">
    <div class="page-header">
      <div class="header-left">
        <a-button type="outline" :icon="'icon-arrow-left'" @click="goBack">返回</a-button>
        <div class="header-info">
          <div class="page-title">
            {{ execution?.dagName || '执行详情' }}
            <a-tag :color="getStatusColor(execution?.status)" size="small" style="margin-left: 12px">
              <template #icon>
                <a-icon v-if="execution?.status === 'RUNNING'" type="icon-loading" :spin="true" />
              </template>
              {{ getStatusLabel(execution?.status) }}
            </a-tag>
          </div>
          <div class="page-subtitle">
            执行ID: #{{ execution?.id }} · 触发方式: {{ execution?.triggerType || '手动' }} · 触发者: {{ execution?.triggeredBy || '-' }}
          </div>
        </div>
      </div>
      <div class="header-right">
        <a-space :size="12">
          <a-button type="outline" :icon="'icon-refresh'" @click="loadAllData">刷新</a-button>
          <a-button
            v-if="execution?.status === 'RUNNING' || execution?.status === 'PENDING'"
            type="outline"
            status="danger"
            :icon="'icon-close-circle'"
            @click="handleCancel"
          >
            取消执行
          </a-button>
        </a-space>
      </div>
    </div>

    <div v-if="taskExecutions.length > 0" class="progress-card">
      <div class="progress-header">
        <div class="progress-title">
          <a-icon type="icon-chart-bar" :size="16" />
          <span>执行进度</span>
        </div>
        <div class="progress-percent">
          <span class="num">{{ progressPercent }}%</span>
          <span class="sub">({{ completedCount }}/{{ taskExecutions.length }} 任务)</span>
        </div>
      </div>
      <a-progress
        :percent="progressPercent"
        :status="progressStatus"
        :stroke-width="12"
        :show-text="false"
        style="margin-top: 10px"
      />
      <div class="progress-legend">
        <div class="legend-item">
          <span class="dot success"></span>成功 {{ successCount }}
        </div>
        <div class="legend-item">
          <span class="dot running"></span>运行中 {{ runningCount }}
        </div>
        <div class="legend-item">
          <span class="dot pending"></span>等待中 {{ pendingCount }}
        </div>
        <div class="legend-item">
          <span class="dot danger"></span>失败/异常 {{ failedCount }}
        </div>
        <div class="legend-item">
          <span class="dot skipped"></span>跳过 {{ skippedCount }}
        </div>
      </div>
    </div>

    <a-row :gutter="20">
      <a-col :xs="24" :md="24" :lg="16">
        <a-card :bordered="false" class="info-card">
          <template #title>
            <div class="card-title">
              <a-icon type="icon-info-circle" :size="16" />
              <span>执行信息</span>
            </div>
          </template>
          <div class="info-grid">
            <div class="info-item">
              <div class="info-label">开始时间</div>
              <div class="info-value">{{ execution?.startTime || '-' }}</div>
            </div>
            <div class="info-item">
              <div class="info-label">结束时间</div>
              <div class="info-value">{{ execution?.endTime || '-' }}</div>
            </div>
            <div class="info-item">
              <div class="info-label">总耗时</div>
              <div class="info-value accent">{{ formatDuration(execution?.startTime, execution?.endTime) }}</div>
            </div>
            <div class="info-item">
              <div class="info-label">任务总数</div>
              <div class="info-value">{{ taskExecutions.length }}</div>
            </div>
            <div class="info-item">
              <div class="info-label">成功</div>
              <div class="info-value success">{{ successCount }}</div>
            </div>
            <div class="info-item">
              <div class="info-label">失败</div>
              <div class="info-value danger">{{ failedCount }}</div>
            </div>
          </div>
          <a-collapse v-if="execution?.errorMessage">
            <a-collapse-item header="错误信息" name="error">
              <pre class="error-msg">{{ execution.errorMessage }}</pre>
            </a-collapse-item>
          </a-collapse>
        </a-card>

        <a-card :bordered="false" class="tasks-card" style="margin-top: 20px">
          <template #title>
            <div class="card-title">
              <a-icon type="icon-list" :size="16" />
              <span>任务执行列表 ({{ taskExecutions.length }})</span>
            </div>
          </template>
          <div class="task-list scrollbar-dark">
            <div
              v-for="(task, idx) in taskExecutions"
              :key="task.id"
              class="task-item"
              :class="{ 'task-item-active': selectedTaskId === task.id }"
              @click="selectTask(task.id)"
            >
              <div class="task-index">{{ String(idx + 1).padStart(2, '0') }}</div>
              <div class="task-status-dot" :style="{ background: getTaskStatusColor(task.status) }"></div>
              <div class="task-info">
                <div class="task-name">{{ task.taskName }}</div>
                <div class="task-meta">
                  <a-tag :color="getTaskStatusColor(task.status)" size="mini">
                    {{ getTaskStatusLabel(task.status) }}
                  </a-tag>
                  <span v-if="task.retryCount > 0" class="retry-tag">
                    重试 {{ task.retryCount }} 次
                  </span>
                  <span class="task-duration">{{ formatDuration(task.startTime, task.endTime) }}</span>
                </div>
              </div>
              <a-icon type="icon-right" :size="14" class="task-arrow" />
            </div>
            <a-empty v-if="taskExecutions.length === 0" description="暂无任务记录" />
          </div>
        </a-card>
      </a-col>

      <a-col :xs="24" :md="24" :lg="8">
        <a-card :bordered="false" class="logs-card">
          <template #title>
            <div class="card-title">
              <a-icon type="icon-file" :size="16" />
              <span class="title-text">
                {{ selectedTaskId ? '任务日志' : '执行日志' }}
                <a-tag v-if="selectedTaskId" size="mini" style="margin-left: 8px">
                  {{ currentTask?.taskName }}
                </a-tag>
              </span>
            </div>
          </template>
          <div class="logs-container scrollbar-dark" ref="logsContainerRef">
            <div v-for="(log, idx) in logs" :key="log.id || idx" class="log-line">
              <span class="log-time">{{ log.timestamp?.slice(11, 19) || '' }}</span>
              <span class="log-level" :class="log.logLevel?.toLowerCase()">
                [{{ log.logLevel || 'INFO' }}]
              </span>
              <span class="log-msg">{{ log.message }}</span>
            </div>
            <a-empty v-if="logs.length === 0" description="暂无日志" />
          </div>
        </a-card>
      </a-col>
    </a-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Message, Modal } from '@arco-design/web-vue'
import {
  getExecutionDetail, getExecutionTasks, getExecutionLogs, cancelExecution
} from '@/api/execution'

const route = useRoute()
const router = useRouter()
const logsContainerRef = ref(null)
const execution = ref(null)
const taskExecutions = ref([])
const logs = ref([])
const selectedTaskId = ref(null)
let refreshTimer = null

const currentTask = computed(() =>
  taskExecutions.value.find(t => t.id === selectedTaskId.value)
)

const successCount = computed(() =>
  taskExecutions.value.filter(t => t.status === 'SUCCESS').length
)
const failedCount = computed(() =>
  taskExecutions.value.filter(t =>
    t.status === 'FAILED' || t.status === 'TIMEOUT' || t.status === 'CANCELLED'
  ).length
)
const runningCount = computed(() =>
  taskExecutions.value.filter(t => t.status === 'RUNNING' || t.status === 'RETRYING').length
)
const pendingCount = computed(() =>
  taskExecutions.value.filter(t => t.status === 'PENDING').length
)
const skippedCount = computed(() =>
  taskExecutions.value.filter(t => t.status === 'SKIPPED').length
)
const completedCount = computed(() =>
  taskExecutions.value.filter(t =>
    ['SUCCESS', 'FAILED', 'TIMEOUT', 'CANCELLED', 'SKIPPED'].includes(t.status)
  ).length
)
const progressPercent = computed(() => {
  if (taskExecutions.value.length === 0) return 0
  return Math.round((completedCount.value / taskExecutions.value.length) * 100)
})
const progressStatus = computed(() => {
  if (execution.value?.status === 'FAILED') return 'error'
  if (execution.value?.status === 'RUNNING') return 'normal'
  if (execution.value?.status === 'SUCCESS') return 'success'
  if (execution.value?.status === 'PARTIAL_SUCCESS') return 'warning'
  if (execution.value?.status === 'CANCELLED') return 'none'
  return 'normal'
})

function getStatusColor(status) {
  const map = {
    PENDING: '#FF7D00', RUNNING: '#165DFF', SUCCESS: '#00B42A',
    PARTIAL_SUCCESS: '#FF7D00', FAILED: '#F53F3F', CANCELLED: '#86909C'
  }
  return map[status] || '#86909C'
}
function getStatusLabel(status) {
  const map = {
    PENDING: '等待中', RUNNING: '运行中', SUCCESS: '成功',
    PARTIAL_SUCCESS: '部分成功', FAILED: '失败', CANCELLED: '已取消'
  }
  return map[status] || status
}
function getTaskStatusColor(status) {
  const map = {
    PENDING: '#FF7D00', RUNNING: '#165DFF', SUCCESS: '#00B42A',
    FAILED: '#F53F3F', SKIPPED: '#86909C', TIMEOUT: '#F53F3F',
    CANCELLED: '#86909C', RETRYING: '#FF7D00'
  }
  return map[status] || '#86909C'
}
function getTaskStatusLabel(status) {
  const map = {
    PENDING: '等待中', RUNNING: '运行中', SUCCESS: '成功',
    FAILED: '失败', SKIPPED: '已跳过', TIMEOUT: '超时',
    CANCELLED: '已取消', RETRYING: '重试中'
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

async function selectTask(id) {
  selectedTaskId.value = id
  await loadLogs()
}

async function loadLogs() {
  const id = route.params.id
  if (selectedTaskId.value) {
    // logs for specific task would load from task log API; for simplicity use full logs
  }
  logs.value = await getExecutionLogs(id)
  nextTick(() => {
    if (logsContainerRef.value) {
      logsContainerRef.value.scrollTop = logsContainerRef.value.scrollHeight
    }
  })
}

async function loadAllData() {
  const id = route.params.id
  execution.value = await getExecutionDetail(id)
  taskExecutions.value = await getExecutionTasks(id)
  await loadLogs()
}

function goBack() {
  router.push('/executions')
}

async function handleCancel() {
  Modal.confirm({
    title: '确认取消',
    content: '确定要取消此执行吗？',
    status: 'warning',
    onOk: async () => {
      await cancelExecution(route.params.id)
      Message.success('已取消')
      loadAllData()
    }
  })
}

onMounted(async () => {
  await loadAllData()
  refreshTimer = setInterval(() => {
    if (execution.value && (execution.value.status === 'RUNNING' || execution.value.status === 'PENDING')) {
      loadAllData()
    }
  }, 3000)
})

onUnmounted(() => {
  if (refreshTimer) clearInterval(refreshTimer)
})
</script>

<style lang="less" scoped>
.execution-detail-page {
  padding: 20px;

  .page-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;
    padding: 18px 22px;
    background: var(--bg-card);
    border: 1px solid var(--border-color);
    border-radius: 12px;
    flex-wrap: wrap;
    gap: 16px;

    .header-left {
      display: flex;
      align-items: center;
      gap: 18px;
      min-width: 0;
      flex: 1;
    }

    .header-info {
      min-width: 0;
      flex: 1;
    }

    .page-title {
      font-size: 20px;
      font-weight: 700;
      color: var(--text-primary);
      display: flex;
      align-items: center;
      flex-wrap: wrap;
    }

    .page-subtitle {
      font-size: 13px;
      color: var(--text-tertiary);
      margin-top: 6px;
    }

    .header-right {
      display: flex;
      align-items: center;
      flex-shrink: 0;
    }
  }

  .progress-card {
    background: var(--bg-card);
    border: 1px solid var(--border-color);
    border-radius: 12px;
    padding: 18px 22px;
    margin-bottom: 20px;

    .progress-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }

    .progress-title {
      display: flex;
      align-items: center;
      gap: 8px;
      font-weight: 600;
      color: var(--text-primary);
    }

    .progress-percent {
      display: flex;
      align-items: baseline;
      gap: 6px;

      .num {
        font-size: 22px;
        font-weight: 700;
        color: var(--accent-primary);
        font-family: Consolas, Monaco, monospace;
      }
      .sub {
        font-size: 12px;
        color: var(--text-tertiary);
      }
    }

    .progress-legend {
      display: flex;
      gap: 18px;
      margin-top: 14px;
      flex-wrap: wrap;

      .legend-item {
        display: flex;
        align-items: center;
        gap: 6px;
        font-size: 12px;
        color: var(--text-secondary);

        .dot {
          width: 8px;
          height: 8px;
          border-radius: 50%;

          &.success { background: var(--accent-success); box-shadow: 0 0 6px var(--accent-success); }
          &.running { background: var(--accent-primary); box-shadow: 0 0 6px var(--accent-primary); }
          &.pending { background: var(--accent-warning); box-shadow: 0 0 6px var(--accent-warning); }
          &.danger { background: var(--accent-danger); box-shadow: 0 0 6px var(--accent-danger); }
          &.skipped { background: var(--text-tertiary); }
        }
      }
    }
  }

  .info-card, .tasks-card, .logs-card {
    border-radius: 12px;
  }

  .logs-card {
    height: 620px;
    display: flex;
    flex-direction: column;

    :deep(.arco-card-body) {
      flex: 1;
      display: flex;
      flex-direction: column;
      min-height: 0;
    }
  }

  .card-title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-weight: 600;
    color: var(--text-primary);

    .title-text {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 4px;
    }
  }

  .info-grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 20px;

    @media (max-width: 768px) {
      grid-template-columns: repeat(2, 1fr);
    }

    .info-item {
      .info-label {
        font-size: 12px;
        color: var(--text-tertiary);
        margin-bottom: 6px;
      }
      .info-value {
        font-size: 18px;
        font-weight: 600;
        color: var(--text-primary);

        &.accent { color: var(--accent-primary); }
        &.success { color: var(--accent-success); }
        &.danger { color: var(--accent-danger); }
      }
    }
  }

  .error-msg {
    background: rgba(245, 63, 63, 0.1);
    padding: 12px;
    border-radius: 6px;
    font-family: Consolas, Monaco, monospace;
    font-size: 12px;
    color: var(--accent-danger);
    white-space: pre-wrap;
    margin: 0;
  }

  .task-list {
    max-height: 440px;
    overflow-y: auto;

    .task-item {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 12px 14px;
      background: var(--bg-card);
      border: 1px solid var(--border-color);
      border-radius: 8px;
      margin-bottom: 8px;
      cursor: pointer;
      transition: all 0.15s;

      &:hover {
        border-color: var(--border-light);
        background: var(--bg-tertiary);
      }

      &.task-item-active {
        border-color: var(--accent-primary);
        background: rgba(22, 93, 255, 0.08);
      }

      .task-index {
        font-family: Consolas, Monaco, monospace;
        font-size: 12px;
        color: var(--text-tertiary);
        width: 28px;
        flex-shrink: 0;
      }

      .task-status-dot {
        width: 10px;
        height: 10px;
        border-radius: 50%;
        flex-shrink: 0;
        box-shadow: 0 0 8px currentColor;
      }

      .task-info {
        flex: 1;
        min-width: 0;

        .task-name {
          font-size: 14px;
          font-weight: 500;
          color: var(--text-primary);
          margin-bottom: 4px;
        }

        .task-meta {
          display: flex;
          align-items: center;
          gap: 10px;
          font-size: 12px;

          .retry-tag {
            color: var(--accent-warning);
          }

          .task-duration {
            color: var(--text-tertiary);
            font-family: Consolas, Monaco, monospace;
          }
        }
      }

      .task-arrow {
        color: var(--text-tertiary);
        flex-shrink: 0;
      }
    }
  }

  .logs-container {
    flex: 1;
    overflow-y: auto;
    background: #060913;
    border-radius: 8px;
    padding: 12px;
    font-family: Consolas, Monaco, monospace;
    font-size: 12px;
    line-height: 1.8;
    min-height: 0;

    .log-line {
      display: flex;
      gap: 8px;

      .log-time {
        color: var(--text-tertiary);
        flex-shrink: 0;
      }

      .log-level {
        flex-shrink: 0;
        font-weight: 600;

        &.info { color: #165DFF; }
        &.warn { color: #FF7D00; }
        &.error { color: #F53F3F; }
      }

      .log-msg {
        color: var(--text-secondary);
        word-break: break-all;
      }
    }
  }
}
</style>
