<template>
  <div class="execution-list-page">
    <a-card :bordered="false" class="list-card">
      <div class="toolbar">
        <div class="toolbar-left">
          <a-select
            v-model="filterStatus"
            placeholder="状态筛选"
            style="width: 160px"
            allow-clear
            @change="loadData"
          >
            <a-option value="PENDING">等待中</a-option>
            <a-option value="RUNNING">运行中</a-option>
            <a-option value="SUCCESS">成功</a-option>
            <a-option value="PARTIAL_SUCCESS">部分成功</a-option>
            <a-option value="FAILED">失败</a-option>
            <a-option value="CANCELLED">已取消</a-option>
          </a-select>
        </div>
        <div class="toolbar-right">
          <a-button type="outline" :icon="'icon-refresh'" @click="handleRefresh">
            {{ autoRefresh ? '停止刷新' : '自动刷新' }}
          </a-button>
          <a-button type="outline" :icon="'icon-reload'" @click="loadData">刷新</a-button>
        </div>
      </div>

      <a-table
        :data="tableData"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        @page-change="handlePageChange"
        @page-size-change="handlePageSizeChange"
        row-key="id"
      >
        <template #columns>
          <a-table-column title="ID" data-index="id" width="70" />
          <a-table-column title="工作流" data-index="dagName" width="200">
            <template #cell="{ record }">
              <div class="dag-cell">
                <div class="icon-badge">
                  <a-icon type="icon-graph" :size="14" />
                </div>
                <span>{{ record.dagName }}</span>
              </div>
            </template>
          </a-table-column>
          <a-table-column title="状态" data-index="status" width="110">
            <template #cell="{ record }">
              <a-tag :color="getStatusColor(record.status)" size="small">
                <template #icon>
                  <a-icon v-if="record.status === 'RUNNING'" type="icon-loading" :spin="true" />
                </template>
                {{ getStatusLabel(record.status) }}
              </a-tag>
            </template>
          </a-table-column>
          <a-table-column title="触发方式" data-index="triggerType" width="100">
            <template #cell="{ record }">
              <span :class="['trigger-type', record.triggerType?.toLowerCase()]">
                {{ record.triggerType === 'MANUAL' ? '手动触发' : record.triggerType }}
              </span>
            </template>
          </a-table-column>
          <a-table-column title="触发者" data-index="triggeredBy" width="100" />
          <a-table-column title="开始时间" data-index="startTime" width="170">
            <template #cell="{ record }">
              <span v-if="record.startTime">{{ record.startTime }}</span>
              <span v-else class="empty-text">-</span>
            </template>
          </a-table-column>
          <a-table-column title="耗时" width="100">
            <template #cell="{ record }">
              <span v-if="record.startTime" class="duration-text">
                {{ formatDuration(record.startTime, record.endTime) }}
              </span>
              <span v-else class="empty-text">-</span>
            </template>
          </a-table-column>
          <a-table-column title="操作" width="180" fixed="right">
            <template #cell="{ record }">
              <a-space size="mini">
                <a-link @click="goToDetail(record.id)">
                  <template #icon><a-icon type="icon-eye" /></template>
                  详情
                </a-link>
                <a-link
                  v-if="record.status === 'RUNNING' || record.status === 'PENDING'"
                  style="color: var(--accent-danger)"
                  @click="handleCancel(record)"
                >
                  <template #icon><a-icon type="icon-close-circle" /></template>
                  取消
                </a-link>
              </a-space>
            </template>
          </a-table-column>
        </template>
      </a-table>
    </a-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { Message, Modal } from '@arco-design/web-vue'
import { listExecutions, cancelExecution } from '@/api/execution'

const router = useRouter()
const loading = ref(false)
const filterStatus = ref('')
const autoRefresh = ref(false)
const tableData = ref([])
let refreshTimer = null

const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showTotal: true,
  showPageSize: true,
  pageSizeOptions: [10, 20, 50]
})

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

async function loadData() {
  loading.value = true
  try {
    const data = await listExecutions({
      pageNum: pagination.current,
      pageSize: pagination.pageSize
    })
    tableData.value = filterStatus.value
      ? data.records.filter(r => r.status === filterStatus.value)
      : data.records
    pagination.total = data.total
  } finally {
    loading.value = false
  }
}

function handlePageChange(page) {
  pagination.current = page
  loadData()
}

function handlePageSizeChange(size) {
  pagination.pageSize = size
  pagination.current = 1
  loadData()
}

function goToDetail(id) {
  router.push(`/executions/${id}`)
}

function handleCancel(record) {
  Modal.confirm({
    title: '确认取消',
    content: `确定要取消执行 "${record.dagName}" 吗？`,
    okText: '取消执行',
    cancelText: '返回',
    status: 'warning',
    onOk: async () => {
      await cancelExecution(record.id)
      Message.success('已取消')
      loadData()
    }
  })
}

function handleRefresh() {
  autoRefresh.value = !autoRefresh.value
  if (autoRefresh.value) {
    refreshTimer = setInterval(loadData, 3000)
  } else {
    clearInterval(refreshTimer)
  }
}

onMounted(loadData)

onUnmounted(() => {
  if (refreshTimer) clearInterval(refreshTimer)
})
</script>

<style lang="less" scoped>
.execution-list-page {
  .list-card {
    border-radius: 12px;
  }

  .toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;

    .toolbar-right {
      display: flex;
      gap: 12px;
    }
  }

  .dag-cell {
    display: flex;
    align-items: center;
    gap: 10px;

    .icon-badge {
      width: 26px;
      height: 26px;
      background: linear-gradient(135deg, rgba(22, 93, 255, 0.3), rgba(15, 198, 194, 0.3));
      border-radius: 6px;
      display: flex;
      align-items: center;
      justify-content: center;
      color: var(--accent-primary);
    }
  }

  .trigger-type {
    padding: 2px 8px;
    border-radius: 4px;
    font-size: 12px;

    &.manual {
      background: rgba(22, 93, 255, 0.15);
      color: var(--accent-primary);
    }
  }

  .duration-text {
    font-family: Consolas, Monaco, monospace;
    font-size: 13px;
    color: var(--text-secondary);
  }

  .empty-text {
    color: var(--text-tertiary);
  }
}
</style>
