<template>
  <div class="dag-editor-page">
    <div class="editor-toolbar">
      <div class="toolbar-left">
        <a-button type="outline" @click="goBack">
          <template #icon><a-icon type="icon-arrow-left" /></template>
          返回
        </a-button>
        <a-divider type="vertical" />
        <a-input
          v-model="workflowData.name"
          placeholder="输入工作流名称..."
          :style="{ width: '260px', fontWeight: 600 }"
          size="large"
        />
        <a-tag v-if="workflowData.status" :color="workflowData.status === 'PUBLISHED' ? '#00B42A' : '#86909C'">
          {{ workflowData.status === 'PUBLISHED' ? '已发布' : '草稿' }}
        </a-tag>
      </div>
      <div class="toolbar-center">
        <a-button-group>
          <a-button type="outline" @click="zoomOut">
            <template #icon><a-icon type="icon-zoom-out" /></template>
          </a-button>
          <a-button type="outline" style="min-width: 60px">{{ Math.round(scale * 100) }}%</a-button>
          <a-button type="outline" @click="zoomIn">
            <template #icon><a-icon type="icon-zoom-in" /></template>
          </a-button>
          <a-button type="outline" @click="resetView">
            <template #icon><a-icon type="icon-fullscreen" /></template>
          </a-button>
        </a-button-group>
        <a-divider type="vertical" />
        <a-button type="outline" @click="clearSelection">
          <template #icon><a-icon type="icon-reload" /></template>
          取消选中
        </a-button>
        <a-button type="outline" @click="deleteSelected" :disabled="!selectedNode && !selectedEdge">
          <template #icon><a-icon type="icon-delete" /></template>
          删除选中
        </a-button>
      </div>
      <div class="toolbar-right">
        <a-button type="outline" @click="saveWorkflow">
          <template #icon><a-icon type="icon-save" /></template>
          保存
        </a-button>
        <a-button type="outline" @click="publishWorkflow" :disabled="!workflowData.id">
          <template #icon><a-icon type="icon-rocket" /></template>
          发布
        </a-button>
        <a-button type="primary" @click="runWorkflow" :disabled="!workflowData.id">
          <template #icon><a-icon type="icon-play-circle" /></template>
          执行
        </a-button>
      </div>
    </div>

    <div class="editor-body">
      <div class="left-panel">
        <div class="panel-header">
          <a-icon type="icon-apps" :size="16" />
          <span>任务组件</span>
        </div>
        <div class="panel-content scrollbar-dark">
          <div class="task-group">
            <div class="group-title">数据处理</div>
            <div
              v-for="type in dataTaskTypes"
              :key="type.value"
              class="task-item"
              draggable="true"
              @dragstart="(e) => onPaletteDragStart(e, type)"
              :style="{ borderLeftColor: type.color }"
            >
              <div class="task-icon" :style="{ color: type.color }">
                <a-icon :type="type.icon" :size="16" />
              </div>
              <div class="task-info">
                <div class="task-name">{{ type.label }}</div>
                <div class="task-desc">{{ type.description }}</div>
              </div>
            </div>
          </div>
          <div class="task-group">
            <div class="group-title">机器学习</div>
            <div
              v-for="type in mlTaskTypes"
              :key="type.value"
              class="task-item"
              draggable="true"
              @dragstart="(e) => onPaletteDragStart(e, type)"
              :style="{ borderLeftColor: type.color }"
            >
              <div class="task-icon" :style="{ color: type.color }">
                <a-icon :type="type.icon" :size="16" />
              </div>
              <div class="task-info">
                <div class="task-name">{{ type.label }}</div>
                <div class="task-desc">{{ type.description }}</div>
              </div>
            </div>
          </div>
          <div class="task-group">
            <div class="group-title">通用任务</div>
            <div
              v-for="type in commonTaskTypes"
              :key="type.value"
              class="task-item"
              draggable="true"
              @dragstart="(e) => onPaletteDragStart(e, type)"
              :style="{ borderLeftColor: type.color }"
            >
              <div class="task-icon" :style="{ color: type.color }">
                <a-icon :type="type.icon" :size="16" />
              </div>
              <div class="task-info">
                <div class="task-name">{{ type.label }}</div>
                <div class="task-desc">{{ type.description }}</div>
              </div>
            </div>
          </div>
        </div>
        <div class="panel-tip">
          <a-icon type="icon-info-circle" :size="14" />
          <span>拖拽组件到画布创建节点</span>
        </div>
      </div>

      <div
        class="canvas-container"
        ref="canvasContainerRef"
        @drop="onCanvasDrop"
        @dragover.prevent
        @click="onCanvasClick"
        @wheel="onCanvasWheel"
        @mousedown="onCanvasMouseDown"
        @mousemove="onCanvasMouseMove"
        @mouseup="onCanvasMouseUp"
        @mouseleave="onCanvasMouseUp"
      >
        <svg class="canvas-svg" :style="{ background: canvasBg }">
          <defs>
            <marker
              id="arrowhead"
              markerWidth="10"
              markerHeight="7"
              refX="9"
              refY="3.5"
              orient="auto"
            >
              <polygon points="0 0, 10 3.5, 0 7" fill="#5b8ff9" />
            </marker>
            <marker
              id="arrowhead-selected"
              markerWidth="10"
              markerHeight="7"
              refX="9"
              refY="3.5"
              orient="auto"
            >
              <polygon points="0 0, 10 3.5, 0 7" fill="#165DFF" />
            </marker>
            <pattern id="grid" width="24" height="24" patternUnits="userSpaceOnUse">
              <path d="M 24 0 L 0 0 0 24" fill="none" stroke="#1e2442" stroke-width="1" />
            </pattern>
          </defs>
          <rect width="100%" height="100%" fill="url(#grid)" />

          <g :transform="`translate(${offsetX}, ${offsetY}) scale(${scale})`">
            <g class="edges-group">
              <g v-for="edge in edges" :key="'edge-' + edge.id">
                <path
                  :d="getEdgePath(edge)"
                  fill="none"
                  :stroke="selectedEdge?.id === edge.id ? '#165DFF' : '#5b8ff9'"
                  stroke-width="selectedEdge?.id === edge.id ? 3 : 2"
                  marker-end="url(#arrowhead)"
                  class="edge-path"
                  @click.stop="selectEdge(edge)"
                  style="cursor: pointer"
                />
                <path
                  :d="getEdgePath(edge)"
                  fill="none"
                  stroke="transparent"
                  stroke-width="16"
                  class="edge-hit"
                  @click.stop="selectEdge(edge)"
                  style="cursor: pointer"
                />
              </g>
            </g>

            <path
              v-if="tempEdge"
              :d="tempEdge"
              fill="none"
              stroke="#165DFF"
              stroke-width="2"
              stroke-dasharray="6,4"
              opacity="0.8"
            />

            <g class="nodes-group">
              <g
                v-for="node in nodes"
                :key="'node-' + node.id"
                :transform="`translate(${node.positionX}, ${node.positionY})`"
                :class="{ 'node-selected': selectedNode?.id === node.id }"
                @mousedown.stop="onNodeMouseDown($event, node)"
                @click.stop="selectNode(node)"
                style="cursor: move"
              >
                <rect
                  :width="nodeWidth"
                  :height="nodeHeight"
                  rx="10"
                  :fill="getNodeBgColor(node)"
                  :stroke="selectedNode?.id === node.id ? '#165DFF' : getNodeColor(node)"
                  stroke-width="selectedNode?.id === node.id ? 2.5 : 1.5"
                  class="node-bg"
                />
                <rect
                  x="0"
                  y="0"
                  :width="nodeWidth"
                  height="4"
                  rx="2"
                  :fill="getNodeColor(node)"
                  class="node-top-bar"
                />
                <circle
                  cx="24"
                  cy="30"
                  r="16"
                  :fill="getNodeColor(node)"
                  opacity="0.15"
                />
                <foreignObject x="8" y="14" :width="nodeWidth - 16" :height="nodeHeight - 16">
                  <div xmlns="http://www.w3.org/1999/xhtml" class="node-content">
                    <div class="node-icon" :style="{ color: getNodeColor(node) }">
                      <a-icon :type="findTaskType(node.taskType)?.icon || 'icon-code'" :size="16" />
                    </div>
                    <div class="node-text">
                      <div class="node-title">{{ node.name }}</div>
                      <div class="node-type">{{ findTaskType(node.taskType)?.label || node.taskType }}</div>
                    </div>
                  </div>
                </foreignObject>
                <circle
                  class="port port-input"
                  cx="0"
                  :cy="nodeHeight / 2"
                  r="7"
                  :fill="getNodeColor(node)"
                  stroke="#0a0e1a"
                  stroke-width="2"
                  @mousedown.stop="onPortMouseDown($event, node, 'input')"
                />
                <circle
                  class="port port-output"
                  :cx="nodeWidth"
                  :cy="nodeHeight / 2"
                  r="7"
                  :fill="getNodeColor(node)"
                  stroke="#0a0e1a"
                  stroke-width="2"
                  @mousedown.stop="onPortMouseDown($event, node, 'output')"
                />
              </g>
            </g>
          </g>
        </svg>

        <div v-if="nodes.length === 0" class="canvas-empty">
          <a-icon type="icon-graph" :size="64" style="opacity: 0.3; color: var(--text-tertiary)" />
          <div class="empty-title">画布为空</div>
          <div class="empty-desc">从左侧拖拽任务组件到此处开始构建DAG</div>
        </div>
      </div>

      <div class="right-panel">
        <div class="panel-header">
          <a-icon type="icon-setting" :size="16" />
          <span>{{ selectedNode ? '节点属性' : selectedEdge ? '连线属性' : '工作流设置' }}</span>
        </div>
        <div class="panel-content scrollbar-dark">
          <div v-if="selectedNode" class="prop-form">
            <a-form :model="selectedNode" layout="vertical">
              <a-form-item label="节点名称">
                <a-input v-model="selectedNode.name" placeholder="输入节点名称" />
              </a-form-item>
              <a-form-item label="节点类型">
                <a-tag :color="getNodeColor(selectedNode)">
                  {{ findTaskType(selectedNode.taskType)?.label || selectedNode.taskType }}
                </a-tag>
              </a-form-item>
              <a-form-item label="节点描述">
                <a-textarea v-model="selectedNode.description" placeholder="节点描述信息" :auto-size="{ minRows: 2 }" />
              </a-form-item>
              <a-divider style="margin: 8px 0" />
              <div class="section-subtitle">重试与超时设置</div>
              <a-form-item label="最大重试次数">
                <a-input-number v-model="selectedNode.maxRetryCount" :min="0" :max="10" style="width: 100%" />
              </a-form-item>
              <a-form-item label="重试间隔(秒)">
                <a-input-number v-model="selectedNode.retryIntervalSeconds" :min="1" :max="3600" style="width: 100%" />
              </a-form-item>
              <a-form-item label="超时时间(秒)">
                <a-input-number v-model="selectedNode.timeoutSeconds" :min="10" :max="7200" style="width: 100%" />
              </a-form-item>
              <a-divider style="margin: 8px 0" />
              <a-form-item label="任务配置(JSON)">
                <a-textarea v-model="selectedNode.config" placeholder='{"key": "value"}' :auto-size="{ minRows: 6, maxRows: 12 }" style="font-family: Consolas, Monaco, monospace; font-size: 12px" />
                <div class="form-tip">支持使用 ${VAR_NAME} 语法引用环境变量</div>
              </a-form-item>
            </a-form>
          </div>

          <div v-else-if="selectedEdge" class="prop-form">
            <a-form layout="vertical">
              <a-form-item label="连线信息">
                <div class="edge-info">
                  <div>源节点: {{ getNodeNameById(selectedEdge.sourceNodeId) }}</div>
                  <div>目标节点: {{ getNodeNameById(selectedEdge.targetNodeId) }}</div>
                </div>
              </a-form-item>
              <a-form-item label="执行条件">
                <a-select v-model="edgeCondition" placeholder="选择执行条件">
                  <a-option value="SUCCESS">上游成功时执行</a-option>
                  <a-option value="ALWAYS">无论上游结果都执行</a-option>
                  <a-option value="FAILED">上游失败时执行</a-option>
                </a-select>
              </a-form-item>
              <a-button type="outline" long status="danger" @click="deleteSelected" style="margin-top: 16px">
                <template #icon><a-icon type="icon-delete" /></template>
                删除此连线
              </a-button>
            </a-form>
          </div>

          <div v-else class="prop-form">
            <a-form :model="workflowData" layout="vertical">
              <a-form-item label="工作流名称">
                <a-input v-model="workflowData.name" placeholder="输入工作流名称" />
              </a-form-item>
              <a-form-item label="工作流描述">
                <a-textarea v-model="workflowData.description" placeholder="工作流描述" :auto-size="{ minRows: 3 }" />
              </a-form-item>
              <a-form-item label="标签(逗号分隔)">
                <a-input v-model="workflowData.tags" placeholder="数据处理,ETL,生产" />
              </a-form-item>
              <a-divider style="margin: 8px 0" />
              <div class="section-subtitle">调度设置</div>
              <a-form-item label="Cron表达式">
                <a-input v-model="workflowData.cronExpression" placeholder="0 0 2 * * ?" />
                <div class="form-tip">例如: 0 0 2 * * ? 表示每天凌晨2点执行</div>
              </a-form-item>
            </a-form>
          </div>

          <div v-if="!selectedEdge" class="vars-section">
            <a-divider style="margin: 8px 0" />
            <div class="section-subtitle">环境变量</div>
            <a-tabs v-model:active-key="activeVarTab" size="small" :animation="false">
              <a-tab-pane key="global" title="全局变量">
                <div class="var-table-wrap">
                  <a-table :data="globalVarList" :pagination="false" size="mini" :bordered="{ cell: true }">
                    <template #columns>
                      <a-table-column title="变量名" :width="88">
                        <template #cell="{ record }">
                          <a-input v-model="record.key" size="mini" placeholder="KEY" allow-clear />
                        </template>
                      </a-table-column>
                      <a-table-column title="变量值">
                        <template #cell="{ record }">
                          <a-input v-model="record.value" size="mini" placeholder="value" allow-clear />
                        </template>
                      </a-table-column>
                      <a-table-column title="" :width="34" align="center">
                        <template #cell="{ rowIndex }">
                          <a-button type="text" status="danger" size="mini" @click="removeGlobalVar(rowIndex)">
                            <template #icon><a-icon type="icon-delete" /></template>
                          </a-button>
                        </template>
                      </a-table-column>
                    </template>
                    <template #empty>
                      <span class="empty-text">暂无全局变量</span>
                    </template>
                  </a-table>
                  <a-button type="dashed" long size="mini" @click="addGlobalVar" class="var-add-btn">
                    <template #icon><a-icon type="icon-plus" /></template>
                    添加变量
                  </a-button>
                </div>
              </a-tab-pane>

              <a-tab-pane key="node" title="当前节点变量" :disabled="!selectedNode">
                <div v-if="selectedNode" class="var-table-wrap">
                  <a-table :data="nodeVarList" :pagination="false" size="mini" :bordered="{ cell: true }">
                    <template #columns>
                      <a-table-column title="变量名" :width="88">
                        <template #cell="{ record }">
                          <a-input v-model="record.key" size="mini" placeholder="KEY" allow-clear />
                        </template>
                      </a-table-column>
                      <a-table-column title="变量值">
                        <template #cell="{ record }">
                          <a-input v-model="record.value" size="mini" placeholder="value" allow-clear />
                        </template>
                      </a-table-column>
                      <a-table-column title="" :width="34" align="center">
                        <template #cell="{ rowIndex }">
                          <a-button type="text" status="danger" size="mini" @click="removeNodeVar(rowIndex)">
                            <template #icon><a-icon type="icon-delete" /></template>
                          </a-button>
                        </template>
                      </a-table-column>
                    </template>
                    <template #empty>
                      <span class="empty-text">暂无节点变量</span>
                    </template>
                  </a-table>
                  <a-button type="dashed" long size="mini" @click="addNodeVar" class="var-add-btn">
                    <template #icon><a-icon type="icon-plus" /></template>
                    添加变量
                  </a-button>
                  <div class="form-tip">节点变量将覆盖同名的全局变量</div>
                </div>
                <a-empty v-else description="请先选择一个节点" :style="{ padding: '24px 0' }" />
              </a-tab-pane>
            </a-tabs>
          </div>
        </div>
        <div class="panel-stats">
          <div class="stat-item">
            <span class="stat-label">节点数</span>
            <span class="stat-value">{{ nodes.length }}</span>
          </div>
          <div class="stat-item">
            <span class="stat-label">连线数</span>
            <span class="stat-value">{{ edges.length }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Message, Modal } from '@arco-design/web-vue'
import { getTaskTypes } from '@/api/meta'
import { getWorkflowDetail, saveWorkflow as saveApi, publishWorkflow as publishApi } from '@/api/workflow'
import { triggerExecution } from '@/api/execution'

const route = useRoute()
const router = useRouter()

const canvasContainerRef = ref(null)
const scale = ref(1)
const offsetX = ref(60)
const offsetY = ref(60)
const isPanning = ref(false)
const panStart = reactive({ x: 0, y: 0 })
const isDraggingNode = ref(false)
const dragNode = ref(null)
const dragStart = reactive({ x: 0, y: 0, nodeX: 0, nodeY: 0 })
const isConnecting = ref(false)
const connectFromNode = ref(null)
const tempEdge = ref(null)

const workflowData = reactive({
  id: null,
  name: '',
  description: '',
  tags: '',
  status: 'DRAFT',
  cronExpression: '',
  variables: ''
})

const nodes = ref([])
const edges = ref([])
const selectedNode = ref(null)
const selectedEdge = ref(null)
const edgeCondition = ref('SUCCESS')

const activeVarTab = ref('global')
const globalVarList = ref([])
const nodeVarList = ref([])

function parseVars(jsonStr) {
  if (!jsonStr) return []
  try {
    const obj = JSON.parse(jsonStr)
    if (obj && typeof obj === 'object' && !Array.isArray(obj)) {
      return Object.keys(obj).map(k => ({ key: k, value: obj[k] == null ? '' : String(obj[k]) }))
    }
  } catch (e) {
    // ignore malformed JSON
  }
  return []
}

function serializeVars(list) {
  const obj = {}
  for (const item of list) {
    const key = (item.key || '').trim()
    if (key) obj[key] = item.value ?? ''
  }
  return Object.keys(obj).length ? JSON.stringify(obj) : ''
}

function addGlobalVar() {
  globalVarList.value.push({ key: '', value: '' })
}

function removeGlobalVar(index) {
  globalVarList.value.splice(index, 1)
}

function addNodeVar() {
  if (!selectedNode.value) return
  nodeVarList.value.push({ key: '', value: '' })
}

function removeNodeVar(index) {
  nodeVarList.value.splice(index, 1)
}

watch(globalVarList, (list) => {
  workflowData.variables = serializeVars(list)
}, { deep: true })

watch(nodeVarList, (list) => {
  if (selectedNode.value) {
    selectedNode.value.variables = serializeVars(list)
  }
}, { deep: true })

watch(selectedNode, (node) => {
  nodeVarList.value = node ? parseVars(node.variables) : []
  if (!node && activeVarTab.value === 'node') {
    activeVarTab.value = 'global'
  }
})


const taskTypes = ref([])
const nodeWidth = 180
const nodeHeight = 72

const canvasBg = '#0a0e1a'

const dataTaskTypes = computed(() => taskTypes.value.filter(t => ['SQL', 'DATA_SYNC', 'DATA_CLEAN'].includes(t.value)))
const mlTaskTypes = computed(() => taskTypes.value.filter(t => ['ML_TRAIN', 'ML_PREDICT'].includes(t.value)))
const commonTaskTypes = computed(() => taskTypes.value.filter(t => ['SHELL', 'HTTP', 'CUSTOM'].includes(t.value)))

function findTaskType(value) {
  return taskTypes.value.find(t => t.value === value)
}

function getNodeColor(node) {
  return findTaskType(node.taskType)?.color || '#86909C'
}

function getNodeBgColor(node) {
  return selectedNode?.id === node.id ? '#1a2045' : '#141a38'
}

function getNodeNameById(id) {
  return nodes.value.find(n => n.id === id)?.name || '未知'
}

function getEdgePath(edge) {
  const source = nodes.value.find(n => n.id === edge.sourceNodeId)
  const target = nodes.value.find(n => n.id === edge.targetNodeId)
  if (!source || !target) return ''

  const x1 = source.positionX + nodeWidth
  const y1 = source.positionY + nodeHeight / 2
  const x2 = target.positionX
  const y2 = target.positionY + nodeHeight / 2

  const dx = Math.abs(x2 - x1)
  const controlOffset = Math.max(40, dx * 0.4)

  return `M ${x1} ${y1} C ${x1 + controlOffset} ${y1}, ${x2 - controlOffset} ${y2}, ${x2} ${y2}`
}

function selectNode(node) {
  selectedNode.value = node
  selectedEdge.value = null
}

function selectEdge(edge) {
  selectedEdge.value = edge
  selectedNode.value = null
  edgeCondition.value = edge.condition || 'SUCCESS'
}

function clearSelection() {
  selectedNode.value = null
  selectedEdge.value = null
}

function deleteSelected() {
  if (selectedNode.value) {
    const id = selectedNode.value.id
    nodes.value = nodes.value.filter(n => n.id !== id)
    edges.value = edges.value.filter(e => e.sourceNodeId !== id && e.targetNodeId !== id)
    selectedNode.value = null
  } else if (selectedEdge.value) {
    edges.value = edges.value.filter(e => e.id !== selectedEdge.value.id)
    selectedEdge.value = null
  }
}

function zoomIn() {
  scale.value = Math.min(2, scale.value + 0.1)
}

function zoomOut() {
  scale.value = Math.max(0.3, scale.value - 0.1)
}

function resetView() {
  scale.value = 1
  offsetX.value = 60
  offsetY.value = 60
}

function goBack() {
  router.push('/workflows')
}

function screenToCanvas(sx, sy) {
  const rect = canvasContainerRef.value.getBoundingClientRect()
  return {
    x: (sx - rect.left - offsetX.value) / scale.value,
    y: (sy - rect.top - offsetY.value) / scale.value
  }
}

function onPaletteDragStart(e, type) {
  e.dataTransfer.setData('taskType', JSON.stringify(type))
  e.dataTransfer.effectAllowed = 'copy'
}

function onCanvasDrop(e) {
  e.preventDefault()
  const data = e.dataTransfer.getData('taskType')
  if (!data) return
  const type = JSON.parse(data)
  const pos = screenToCanvas(e.clientX, e.clientY)

  const newNode = {
    id: Date.now() + Math.floor(Math.random() * 1000),
    name: type.label,
    description: '',
    taskType: type.value,
    config: '',
    variables: '',
    positionX: pos.x - nodeWidth / 2,
    positionY: pos.y - nodeHeight / 2,
    maxRetryCount: 3,
    retryIntervalSeconds: 10,
    timeoutSeconds: 600
  }
  nodes.value.push(newNode)
  selectNode(newNode)
}

function onCanvasClick() {
  if (!isDraggingNode.value && !isConnecting.value && !isPanning.value) {
    clearSelection()
  }
}

function onCanvasWheel(e) {
  e.preventDefault()
  const delta = e.deltaY > 0 ? -0.05 : 0.05
  scale.value = Math.max(0.3, Math.min(2, scale.value + delta))
}

function onCanvasMouseDown(e) {
  if (e.target === canvasContainerRef.value || e.target.tagName === 'svg' || (e.target.tagName === 'rect' && e.target.getAttribute('width') === '100%')) {
    isPanning.value = true
    panStart.x = e.clientX - offsetX.value
    panStart.y = e.clientY - offsetY.value
    canvasContainerRef.value.style.cursor = 'grabbing'
  }
}

function onCanvasMouseMove(e) {
  if (isPanning.value) {
    offsetX.value = e.clientX - panStart.x
    offsetY.value = e.clientY - panStart.y
  }
  if (isDraggingNode.value && dragNode.value) {
    const pos = screenToCanvas(e.clientX, e.clientY)
    dragNode.value.positionX = Math.round(dragStart.nodeX + (pos.x - dragStart.x))
    dragNode.value.positionY = Math.round(dragStart.nodeY + (pos.y - dragStart.y))
  }
  if (isConnecting.value && connectFromNode.value) {
    const pos = screenToCanvas(e.clientX, e.clientY)
    const sx = connectFromNode.value.positionX + nodeWidth
    const sy = connectFromNode.value.positionY + nodeHeight / 2
    const dx = Math.abs(pos.x - sx)
    const offset = Math.max(40, dx * 0.4)
    tempEdge.value = `M ${sx} ${sy} C ${sx + offset} ${sy}, ${pos.x - offset} ${pos.y}, ${pos.x} ${pos.y}`
  }
}

function handleMouseUpGlobal(e) {
  if (isConnecting.value && connectFromNode.value) {
    let targetNode = null
    for (const n of nodes.value) {
      const pos = screenToCanvas(e.clientX, e.clientY)
      const nx = n.positionX
      const ny = n.positionY + nodeHeight / 2
      if (Math.hypot(pos.x - nx, pos.y - ny) < 20 / scale.value) {
        targetNode = n
        break
      }
    }
    if (targetNode && targetNode.id !== connectFromNode.value.id) {
      const exists = edges.value.some(ed =>
        ed.sourceNodeId === connectFromNode.value.id && ed.targetNodeId === targetNode.id
      )
      if (!exists) {
        edges.value.push({
          id: Date.now(),
          sourceNodeId: connectFromNode.value.id,
          targetNodeId: targetNode.id,
          condition: 'SUCCESS'
        })
      }
    }
    isConnecting.value = false
    tempEdge.value = null
    connectFromNode.value = null
  }
}

function onCanvasMouseUp(e) {
  isPanning.value = false
  isDraggingNode.value = false
  dragNode.value = null
  if (canvasContainerRef.value) canvasContainerRef.value.style.cursor = 'default'
  handleMouseUpGlobal(e)
}

function onNodeMouseDown(e, node) {
  isDraggingNode.value = true
  dragNode.value = node
  const pos = screenToCanvas(e.clientX, e.clientY)
  dragStart.x = pos.x
  dragStart.y = pos.y
  dragStart.nodeX = node.positionX
  dragStart.nodeY = node.positionY
}

function onPortMouseDown(e, node, portType) {
  if (portType === 'output') {
    isConnecting.value = true
    connectFromNode.value = node
    const pos = screenToCanvas(e.clientX, e.clientY)
    const sx = node.positionX + nodeWidth
    const sy = node.positionY + nodeHeight / 2
    tempEdge.value = `M ${sx} ${sy} L ${pos.x} ${pos.y}`
  }
}

async function saveWorkflow() {
  if (!workflowData.name.trim()) {
    Message.warning('请输入工作流名称')
    return
  }
  try {
    const res = await saveApi({
      id: workflowData.id,
      name: workflowData.name,
      description: workflowData.description,
      tags: workflowData.tags,
      cronExpression: workflowData.cronExpression,
      variables: workflowData.variables,
      nodes: nodes.value,
      edges: edges.value
    })
    workflowData.id = res.id
    workflowData.status = res.status
    Message.success('保存成功')
  } catch (e) {
    Message.error(e.message || '保存失败')
  }
}

async function publishWorkflow() {
  Modal.confirm({
    title: '确认发布',
    content: '发布后工作流状态将变为"已发布"，确定继续吗？',
    onOk: async () => {
      await publishApi(workflowData.id)
      workflowData.status = 'PUBLISHED'
      Message.success('发布成功')
    }
  })
}

async function runWorkflow() {
  Modal.confirm({
    title: '确认执行',
    content: '立即执行该工作流？',
    onOk: async () => {
      const res = await triggerExecution({ dagId: workflowData.id, triggeredBy: 'admin' })
      Message.success('已触发执行')
      router.push(`/executions/${res.id}`)
    }
  })
}

async function loadData() {
  const id = route.params.id
  if (id) {
    try {
      const data = await getWorkflowDetail(id)
      workflowData.id = data.id
      workflowData.name = data.name
      workflowData.description = data.description || ''
      workflowData.tags = data.tags || ''
      workflowData.status = data.status
      workflowData.cronExpression = data.cronExpression || ''
      workflowData.variables = data.variables || ''
      nodes.value = (data.nodes || []).map(n => ({ ...n, variables: n.variables || '' }))
      edges.value = data.edges || []
      globalVarList.value = parseVars(workflowData.variables)
      if (selectedNode.value) {
        nodeVarList.value = parseVars(selectedNode.value.variables)
      }
    } catch (e) {
      Message.error('加载失败')
    }
  }
}

const fallbackTaskTypes = [
  { value: 'SHELL', label: 'Shell脚本', icon: 'icon-terminal', color: '#165DFF', description: '执行Shell命令' },
  { value: 'HTTP', label: 'HTTP请求', icon: 'icon-global', color: '#00B42A', description: '发送HTTP请求' },
  { value: 'SQL', label: 'SQL执行', icon: 'icon-storage', color: '#722ED1', description: '执行SQL语句' },
  { value: 'DATA_SYNC', label: '数据同步', icon: 'icon-swap', color: '#FF7D00', description: '数据同步ETL' },
  { value: 'DATA_CLEAN', label: '数据清洗', icon: 'icon-filter', color: '#14C9C9', description: '数据清洗预处理' },
  { value: 'ML_TRAIN', label: '模型训练', icon: 'icon-bulb', color: '#F53F3F', description: 'ML模型训练' },
  { value: 'ML_PREDICT', label: '模型预测', icon: 'icon-chart-line', color: '#86909C', description: 'ML批量预测' },
  { value: 'CUSTOM', label: '自定义任务', icon: 'icon-code', color: '#FF9A2E', description: '自定义任务类型' }
]

onMounted(async () => {
  try {
    taskTypes.value = await getTaskTypes()
  } catch (e) {
    taskTypes.value = fallbackTaskTypes
  }
  await loadData()
})
</script>

<style lang="less" scoped>
.dag-editor-page {
  height: calc(100vh - 60px - 48px);
  display: flex;
  flex-direction: column;
}

.editor-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 20px;
  background: var(--bg-secondary);
  border-bottom: 1px solid var(--border-color);

  .toolbar-left, .toolbar-center, .toolbar-right {
    display: flex;
    align-items: center;
    gap: 12px;
  }
}

.editor-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.left-panel, .right-panel {
  width: 260px;
  background: var(--bg-secondary);
  border-right: 1px solid var(--border-color);
  display: flex;
  flex-direction: column;
}

.right-panel {
  width: 300px;
  border-right: none;
  border-left: 1px solid var(--border-color);
}

.panel-header {
  padding: 14px 18px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: var(--text-primary);
  border-bottom: 1px solid var(--border-color);
  font-size: 14px;
}

.panel-content {
  flex: 1;
  padding: 14px;
  overflow-y: auto;
}

.panel-tip {
  padding: 12px 14px;
  font-size: 12px;
  color: var(--text-tertiary);
  border-top: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  gap: 6px;
}

.task-group {
  margin-bottom: 20px;

  .group-title {
    font-size: 12px;
    color: var(--text-tertiary);
    padding: 4px 2px 10px;
    letter-spacing: 0.5px;
    text-transform: uppercase;
  }
}

.task-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  background: var(--bg-card);
  border-radius: 8px;
  margin-bottom: 8px;
  border-left: 3px solid;
  cursor: grab;
  transition: all 0.2s;

  &:hover {
    background: var(--bg-tertiary);
    transform: translateX(3px);
  }

  &:active {
    cursor: grabbing;
  }

  .task-icon {
    width: 28px;
    height: 28px;
    border-radius: 7px;
    background: rgba(255, 255, 255, 0.05);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  .task-name {
    font-size: 13px;
    font-weight: 500;
    color: var(--text-primary);
    margin-bottom: 2px;
  }

  .task-desc {
    font-size: 11px;
    color: var(--text-tertiary);
  }
}

.canvas-container {
  flex: 1;
  position: relative;
  overflow: hidden;
  background: var(--bg-primary);
  cursor: default;
}

.canvas-svg {
  width: 100%;
  height: 100%;
  display: block;
}

.node-bg {
  filter: drop-shadow(0 4px 12px rgba(0, 0, 0, 0.4));
  transition: all 0.15s;
}

.node-selected .node-bg {
  filter: drop-shadow(0 0 0 2px var(--accent-primary)) drop-shadow(0 4px 16px rgba(22, 93, 255, 0.4));
}

.port {
  cursor: crosshair;
  transition: all 0.2s;
  opacity: 0.8;
}

.edge-path {
  transition: all 0.15s;
}

.canvas-empty {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  text-align: center;
  pointer-events: none;

  .empty-title {
    font-size: 18px;
    color: var(--text-secondary);
    margin-top: 16px;
    font-weight: 500;
  }

  .empty-desc {
    font-size: 13px;
    color: var(--text-tertiary);
    margin-top: 6px;
  }
}

.prop-form {
  .section-subtitle {
    font-size: 12px;
    color: var(--text-tertiary);
    padding: 4px 0 10px;
    letter-spacing: 0.5px;
  }

  .form-tip {
    font-size: 11px;
    color: var(--text-tertiary);
    margin-top: 6px;
  }

  .edge-info {
    font-size: 13px;
    line-height: 1.8;
    color: var(--text-secondary);
    padding: 10px 12px;
    background: var(--bg-card);
    border-radius: 6px;
  }
}

.vars-section {
  .section-subtitle {
    font-size: 12px;
    color: var(--text-tertiary);
    padding: 4px 0 10px;
    letter-spacing: 0.5px;
  }

  .form-tip {
    font-size: 11px;
    color: var(--text-tertiary);
    margin-top: 6px;
  }

  .empty-text {
    color: var(--text-tertiary);
    font-size: 12px;
  }

  :deep(.arco-tabs-content) {
    padding-top: 8px;
  }

  .var-table-wrap {
    :deep(.arco-table-th) {
      padding: 6px 8px;
      font-size: 12px;
    }

    :deep(.arco-table-td) {
      padding: 4px 6px;
    }

    :deep(.arco-input-wrapper) {
      background: var(--bg-card) !important;
    }
  }

  .var-add-btn {
    margin-top: 8px;
    border-style: dashed !important;
  }
}

.panel-stats {
  display: flex;
  padding: 14px;
  border-top: 1px solid var(--border-color);
  gap: 20px;

  .stat-item {
    flex: 1;
    text-align: center;

    .stat-label {
      display: block;
      font-size: 11px;
      color: var(--text-tertiary);
      margin-bottom: 4px;
    }

    .stat-value {
      font-size: 20px;
      font-weight: 700;
      color: var(--accent-primary);
    }
  }
}

:deep(.foreignObject body) {
  margin: 0;
  background: transparent;
}

.node-content {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--text-primary);

  .node-icon {
    width: 32px;
    height: 32px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  .node-text {
    flex: 1;
    min-width: 0;

    .node-title {
      font-size: 13px;
      font-weight: 600;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .node-type {
      font-size: 11px;
      color: var(--text-tertiary);
      margin-top: 2px;
    }
  }
}
</style>
