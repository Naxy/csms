<template>
  <div>
    <el-card class="search-card" shadow="never">
      <el-form :model="query" inline>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width:130px">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.type" placeholder="全部" clearable style="width:120px">
            <el-option v-for="t in typeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="query.priority" placeholder="全部" clearable style="width:110px">
            <el-option v-for="p in priorityOptions" :key="p.value" :label="p.label" :value="p.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="工单标题/编号" clearable style="width:160px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button @click="resetQuery">重置</el-button>
          <el-button type="success" @click="showCreate = true">新建工单</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" style="margin-top:16px">
      <el-table :data="tickets" v-loading="loading" stripe border>
        <el-table-column prop="ticketNo" label="工单编号" width="190" />
        <el-table-column prop="title" label="标题" show-overflow-tooltip />
        <el-table-column prop="username" label="用户" width="90" />
        <el-table-column prop="type" label="类型" width="90">
          <template #default="{ row }">{{ typeLabel(row.type) }}</template>
        </el-table-column>
        <el-table-column prop="priority" label="优先级" width="90">
          <template #default="{ row }">
            <el-tag :type="priorityType(row.priority)" size="small">{{ priorityLabel(row.priority) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="assignedToName" label="负责客服" width="110" />
        <el-table-column prop="createdAt" label="创建时间" width="160" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="viewTicket(row)">详情</el-button>
            <el-button
              v-if="row.status === 'OPEN'"
              size="small" type="primary"
              @click="assignTicket(row)">分配</el-button>
            <el-button
              v-if="row.status === 'IN_PROGRESS'"
              size="small" type="success"
              @click="resolveTicket(row)">解决</el-button>
            <el-button
              v-if="['OPEN','IN_PROGRESS','RESOLVED'].includes(row.status)"
              size="small" type="danger"
              @click="closeTicket(row)">关闭</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        layout="total, prev, pager, next"
        style="margin-top:16px"
        @change="loadData"
      />
    </el-card>

    <!-- 详情 -->
    <el-dialog v-model="showDetail" title="工单详情" width="600px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="工单编号">{{ current.ticketNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusType(current.status)">{{ statusLabel(current.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="用户">{{ current.username }}</el-descriptions-item>
        <el-descriptions-item label="类型">{{ typeLabel(current.type) }}</el-descriptions-item>
        <el-descriptions-item label="优先级">{{ priorityLabel(current.priority) }}</el-descriptions-item>
        <el-descriptions-item label="关联订单">{{ current.orderNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="标题" :span="2">{{ current.title }}</el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">{{ current.description }}</el-descriptions-item>
        <el-descriptions-item label="解决方案" :span="2">{{ current.resolution || '-' }}</el-descriptions-item>
        <el-descriptions-item label="负责客服" :span="2">{{ current.assignedToName || '未分配' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 新建工单 -->
    <el-dialog v-model="showCreate" title="新建工单" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="用户ID" required><el-input v-model="form.userId" /></el-form-item>
        <el-form-item label="用户名" required><el-input v-model="form.username" /></el-form-item>
        <el-form-item label="关联订单"><el-input v-model="form.orderNo" placeholder="可选" /></el-form-item>
        <el-form-item label="标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="描述" required>
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="类型" required>
          <el-select v-model="form.type" style="width:100%">
            <el-option v-for="t in typeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="form.priority" style="width:100%">
            <el-option v-for="p in priorityOptions" :key="p.value" :label="p.label" :value="p.value" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreate = false">取消</el-button>
        <el-button type="primary" @click="submitCreate">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分配客服 -->
    <el-dialog v-model="showAssign" title="分配客服" width="400px">
      <el-form label-width="80px">
        <el-form-item label="客服ID"><el-input v-model="assignForm.agentId" /></el-form-item>
        <el-form-item label="客服名称"><el-input v-model="assignForm.agentName" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAssign = false">取消</el-button>
        <el-button type="primary" @click="submitAssign">确定</el-button>
      </template>
    </el-dialog>

    <!-- 解决工单 -->
    <el-dialog v-model="showResolve" title="填写解决方案" width="460px">
      <el-input v-model="resolveText" type="textarea" :rows="4" placeholder="请描述解决方案..." />
      <template #footer>
        <el-button @click="showResolve = false">取消</el-button>
        <el-button type="primary" @click="submitResolve">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { ticketApi } from '@/api/ticket'

const loading = ref(false)
const tickets = ref([])
const total = ref(0)
const showDetail = ref(false)
const showCreate = ref(false)
const showAssign = ref(false)
const showResolve = ref(false)
const current = ref({})
const resolveText = ref('')

const query = reactive({ page: 1, size: 10, status: '', type: '', priority: '', keyword: '' })
const form = reactive({ userId: '', username: '', orderNo: '', title: '', description: '', type: 'OTHER', priority: 'MEDIUM' })
const assignForm = reactive({ ticketId: null, agentId: '', agentName: '' })

const statusOptions = [
  { value: 'OPEN', label: '待处理' },
  { value: 'IN_PROGRESS', label: '处理中' },
  { value: 'RESOLVED', label: '已解决' },
  { value: 'CLOSED', label: '已关闭' }
]
const typeOptions = [
  { value: 'REFUND', label: '退款申请' },
  { value: 'LOGISTICS', label: '物流问题' },
  { value: 'QUALITY', label: '质量问题' },
  { value: 'OTHER', label: '其他' }
]
const priorityOptions = [
  { value: 'LOW', label: '低' },
  { value: 'MEDIUM', label: '中' },
  { value: 'HIGH', label: '高' },
  { value: 'URGENT', label: '紧急' }
]

const statusLabel = (s) => statusOptions.find(o => o.value === s)?.label || s
const typeLabel = (s) => typeOptions.find(o => o.value === s)?.label || s
const priorityLabel = (s) => priorityOptions.find(o => o.value === s)?.label || s
const statusType = (s) => ({ OPEN: 'warning', IN_PROGRESS: 'primary', RESOLVED: 'success', CLOSED: 'info' })[s] || ''
const priorityType = (s) => ({ LOW: 'info', MEDIUM: '', HIGH: 'warning', URGENT: 'danger' })[s] || ''

async function loadData() {
  loading.value = true
  try {
    const res = await ticketApi.list(query)
    tickets.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  Object.assign(query, { page: 1, size: 10, status: '', type: '', priority: '', keyword: '' })
  loadData()
}

function viewTicket(row) { current.value = row; showDetail.value = true }

function assignTicket(row) {
  assignForm.ticketId = row.id
  assignForm.agentId = ''
  assignForm.agentName = ''
  showAssign.value = true
}

function resolveTicket(row) {
  current.value = row
  resolveText.value = ''
  showResolve.value = true
}

async function closeTicket(row) {
  await ticketApi.close(row.id)
  ElMessage.success('工单已关闭')
  loadData()
}

async function submitCreate() {
  await ticketApi.create(form)
  ElMessage.success('工单创建成功')
  showCreate.value = false
  loadData()
}

async function submitAssign() {
  await ticketApi.assign(assignForm.ticketId, Number(assignForm.agentId), assignForm.agentName)
  ElMessage.success('分配成功')
  showAssign.value = false
  loadData()
}

async function submitResolve() {
  await ticketApi.resolve(current.value.id, resolveText.value)
  ElMessage.success('工单已解决')
  showResolve.value = false
  loadData()
}

onMounted(loadData)
</script>
