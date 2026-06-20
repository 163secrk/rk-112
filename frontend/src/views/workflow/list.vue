<template>
  <div class="workflow-list-page">
    <a-card :bordered="false" class="list-card">
      <div class="toolbar">
        <div class="toolbar-left">
          <a-input-search
            v-model="searchKeyword"
            placeholder="搜索工作流名称..."
            style="width: 280px"
            @search="loadData"
            @clear="loadData"
            allow-clear
          />
        </div>
        <div class="toolbar-right">
          <a-button type="outline" :icon="'icon-refresh'" @click="loadData">刷新</a-button>
          <a-button type="primary" :icon="'icon-plus'" @click="createWorkflow">新建工作流</a-button>
        </div>
      </div>

      <a-table
        :data="tableData"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :stripe="false"
        @page-change="handlePageChange"
        @page-size-change="handlePageSizeChange"
      >
        <template #columns>
          <a-table-column title="ID" data-index="id" :width="64" align="center" />
          <a-table-column title="名称" data-index="name" :min-width="180">
            <template #cell="{ record }">
              <div class="workflow-name-cell">
                <div class="icon-badge">
                  <a-icon type="icon-graph" :size="16" />
                </div>
                <a-link @click="goToEditor(record.id)">{{ record.name }}</a-link>
              </div>
            </template>
          </a-table-column>
          <a-table-column title="描述" data-index="description" ellipsis :min-width="180" />
          <a-table-column title="标签" data-index="tags" :width="140">
            <template #cell="{ record }">
              <a-space v-if="record.tags" size="mini">
                <a-tag v-for="tag in record.tags.split(',').slice(0, 2)" :key="tag" size="small">
                  {{ tag }}
                </a-tag>
              </a-space>
              <span v-else class="empty-text">-</span>
            </template>
          </a-table-column>
          <a-table-column title="状态" data-index="status" :width="90">
            <template #cell="{ record }">
              <a-tag :color="getStatusColor(record.status)" size="small">
                {{ getStatusLabel(record.status) }}
              </a-tag>
            </template>
          </a-table-column>
          <a-table-column title="Cron" data-index="cronExpression" :width="140">
            <template #cell="{ record }">
              <span v-if="record.cronExpression" class="cron-text">{{ record.cronExpression }}</span>
              <span v-else class="empty-text">-</span>
            </template>
          </a-table-column>
          <a-table-column title="最后执行" data-index="lastExecuteTime" :width="150">
            <template #cell="{ record }">
              <span v-if="record.lastExecuteTime">{{ record.lastExecuteTime }}</span>
              <span v-else class="empty-text">从未执行</span>
            </template>
          </a-table-column>
          <a-table-column title="创建时间" data-index="createdAt" :width="150" />
          <a-table-column title="操作" :width="220" align="center">
            <template #cell="{ record }">
              <a-space size="mini" wrap="false">
                <a-link @click="goToEditor(record.id)" style="white-space: nowrap">
                  <template #icon><a-icon type="icon-edit" /></template>
                  编辑
                </a-link>
                <a-link @click="handleTrigger(record)" style="white-space: nowrap">
                  <template #icon><a-icon type="icon-play-circle" /></template>
                  执行
                </a-link>
                <a-popconfirm
                  content="确定要删除此工作流吗？"
                  position="br"
                  @ok="handleDelete(record.id)"
                >
                  <a-link style="color: var(--accent-danger); white-space: nowrap">
                    <template #icon><a-icon type="icon-delete" /></template>
                    删除
                  </a-link>
                </a-popconfirm>
              </a-space>
            </template>
          </a-table-column>
        </template>
      </a-table>
    </a-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Message, Modal } from '@arco-design/web-vue'
import { listWorkflows, deleteWorkflow } from '@/api/workflow'
import { triggerExecution } from '@/api/execution'

const router = useRouter()
const loading = ref(false)
const searchKeyword = ref('')
const tableData = ref([])
const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showTotal: true,
  showPageSize: true,
  pageSizeOptions: [10, 20, 50]
})

function getStatusColor(status) {
  const map = { DRAFT: '#86909C', PUBLISHED: '#00B42A', ARCHIVED: '#F53F3F' }
  return map[status] || '#86909C'
}

function getStatusLabel(status) {
  const map = { DRAFT: '草稿', PUBLISHED: '已发布', ARCHIVED: '已归档' }
  return map[status] || status
}

async function loadData() {
  loading.value = true
  try {
    const data = await listWorkflows({
      keyword: searchKeyword.value,
      pageNum: pagination.current,
      pageSize: pagination.pageSize
    })
    tableData.value = data.records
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

function createWorkflow() {
  router.push('/workflows/editor')
}

function goToEditor(id) {
  router.push(`/workflows/editor/${id}`)
}

async function handleDelete(id) {
  await deleteWorkflow(id)
  Message.success('删除成功')
  loadData()
}

async function handleTrigger(record) {
  Modal.confirm({
    title: '确认执行',
    content: `确定要立即执行工作流 "${record.name}" 吗？`,
    okText: '执行',
    cancelText: '取消',
    onOk: async () => {
      const res = await triggerExecution({ dagId: record.id, triggeredBy: 'admin' })
      Message.success('已触发执行')
      router.push(`/executions/${res.id}`)
    }
  })
}

onMounted(loadData)
</script>

<style lang="less" scoped>
.workflow-list-page {
  padding: 20px;

  .list-card {
    border-radius: 12px;
  }

  .toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;
    flex-wrap: wrap;
    gap: 12px;

    .toolbar-left {
      display: flex;
      align-items: center;
      gap: 12px;
      flex: 1;
      min-width: 0;
    }

    .toolbar-right {
      display: flex;
      gap: 12px;
      flex-shrink: 0;
    }
  }

  .workflow-name-cell {
    display: flex;
    align-items: center;
    gap: 10px;

    .icon-badge {
      width: 28px;
      height: 28px;
      background: linear-gradient(135deg, rgba(22, 93, 255, 0.3), rgba(15, 198, 194, 0.3));
      border-radius: 7px;
      display: flex;
      align-items: center;
      justify-content: center;
      color: var(--accent-primary);
      flex-shrink: 0;
    }
  }

  .cron-text {
    font-family: 'Consolas', 'Monaco', monospace;
    font-size: 12px;
    background: var(--bg-tertiary);
    padding: 3px 8px;
    border-radius: 4px;
  }

  .empty-text {
    color: var(--text-tertiary);
  }
}
</style>
