<template>
  <div>
    <!-- 搜索栏 -->
    <el-card class="search-card" shadow="never">
      <el-form :model="query" inline>
        <el-form-item label="订单编号">
          <el-input v-model="query.orderNo" placeholder="请输入订单编号" clearable style="width:180px" />
        </el-form-item>
        <el-form-item label="用户ID">
          <el-input v-model="query.userId" placeholder="用户ID" clearable style="width:120px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部状态" clearable style="width:140px">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="收货人/用户名" clearable style="width:160px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button @click="resetQuery">重置</el-button>
          <el-button type="success" @click="showCreate = true">新建订单</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 表格 -->
    <el-card shadow="never" style="margin-top:16px">
      <el-table :data="orders" v-loading="loading" stripe border @row-click="viewOrder" style="cursor:pointer">
        <el-table-column prop="orderNo" label="订单编号" width="200" />
        <el-table-column prop="username" label="用户" width="100" />
        <el-table-column prop="receiverName" label="收货人" width="100" />
        <el-table-column prop="productInfo" label="商品" show-overflow-tooltip />
        <el-table-column prop="totalAmount" label="金额" width="100">
          <template #default="{ row }">¥{{ row.totalAmount }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="下单时间" width="160" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <div @click.stop style="display:inline-flex;gap:6px;flex-wrap:wrap">
            <el-button size="small" @click="viewOrder(row)">详情</el-button>
            <el-button
              v-if="row.status === 'PENDING_PAYMENT'"
              size="small" type="success"
              @click="doTransition(row, 'PAID')">标记已付</el-button>
            <el-button
              v-if="row.status === 'PAID'"
              size="small" type="primary"
              @click="doTransition(row, 'SHIPPED')">标记发货</el-button>
            <el-button
              v-if="row.status === 'SHIPPED'"
              size="small" type="success"
              @click="doTransition(row, 'COMPLETED')">标记完成</el-button>
            <el-button
              v-if="['PAID','SHIPPED'].includes(row.status)"
              size="small" type="warning"
              @click="doTransition(row, 'REFUNDING')">退款</el-button>
            <el-button
              v-if="row.status === 'REFUNDING'"
              size="small" type="danger"
              @click="doTransition(row, 'REFUNDED')">完成退款</el-button>
            </div>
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

    <!-- 详情对话框 -->
    <el-dialog v-model="showDetail" title="订单详情" width="600px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="订单编号">{{ current.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusType(current.status)">{{ statusLabel(current.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="用户">{{ current.username }}</el-descriptions-item>
        <el-descriptions-item label="收货人">{{ current.receiverName }}</el-descriptions-item>
        <el-descriptions-item label="收货电话">{{ current.receiverPhone }}</el-descriptions-item>
        <el-descriptions-item label="金额">¥{{ current.totalAmount }}</el-descriptions-item>
        <el-descriptions-item label="收货地址" :span="2">{{ current.receiverAddress }}</el-descriptions-item>
        <el-descriptions-item label="商品信息" :span="2">{{ current.productInfo }}</el-descriptions-item>
        <el-descriptions-item label="物流公司">{{ current.shippingCompany || '-' }}</el-descriptions-item>
        <el-descriptions-item label="物流单号">{{ current.trackingNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="下单时间" :span="2">{{ current.createdAt }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 新建订单对话框 -->
    <el-dialog v-model="showCreate" title="新建订单" width="560px">
      <el-form :model="form" label-width="100px" ref="formRef">
        <el-form-item label="用户ID" prop="userId" required>
          <el-input v-model="form.userId" />
        </el-form-item>
        <el-form-item label="用户名" prop="username" required>
          <el-input v-model="form.username" />
        </el-form-item>
        <el-form-item label="收货人" prop="receiverName" required>
          <el-input v-model="form.receiverName" />
        </el-form-item>
        <el-form-item label="收货电话" prop="receiverPhone" required>
          <el-input v-model="form.receiverPhone" />
        </el-form-item>
        <el-form-item label="收货地址" prop="receiverAddress" required>
          <el-input v-model="form.receiverAddress" type="textarea" />
        </el-form-item>
        <el-form-item label="商品信息" prop="productInfo" required>
          <el-input v-model="form.productInfo" placeholder='如：[{"name":"iPhone","qty":1,"price":8999}]' type="textarea" />
        </el-form-item>
        <el-form-item label="总金额" prop="totalAmount" required>
          <el-input-number v-model="form.totalAmount" :min="0.01" :precision="2" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreate = false">取消</el-button>
        <el-button type="primary" @click="submitCreate">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api/order'

const loading = ref(false)
const orders = ref([])
const total = ref(0)
const showDetail = ref(false)
const showCreate = ref(false)
const current = ref({})

const query = reactive({ page: 1, size: 10, status: '', orderNo: '', userId: '', keyword: '' })
const form = reactive({ userId: '', username: '', receiverName: '', receiverPhone: '', receiverAddress: '', productInfo: '', totalAmount: 0.01, remark: '' })

const statusOptions = [
  { value: 'PENDING_PAYMENT', label: '待支付' },
  { value: 'PAID', label: '已支付' },
  { value: 'SHIPPED', label: '已发货' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'REFUNDING', label: '退款中' },
  { value: 'REFUNDED', label: '已退款' },
  { value: 'CANCELLED', label: '已取消' }
]

const statusLabel = (s) => statusOptions.find(o => o.value === s)?.label || s
const statusType = (s) => ({
  PENDING_PAYMENT: 'warning', PAID: 'primary', SHIPPED: 'primary',
  COMPLETED: 'success', REFUNDING: 'danger', REFUNDED: 'info', CANCELLED: 'info'
})[s] || ''

async function loadData() {
  loading.value = true
  try {
    const res = await orderApi.list(query)
    orders.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  Object.assign(query, { page: 1, size: 10, status: '', orderNo: '', userId: '', keyword: '' })
  loadData()
}

function viewOrder(row) {
  current.value = row
  showDetail.value = true
}

async function doTransition(row, status) {
  await orderApi.transition(row.id, status)
  ElMessage.success('状态已更新')
  loadData()
}

async function submitCreate() {
  await orderApi.create(form)
  ElMessage.success('订单创建成功')
  showCreate.value = false
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.search-card { margin-bottom: 0; }
</style>
