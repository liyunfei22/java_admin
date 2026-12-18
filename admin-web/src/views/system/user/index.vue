<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as api from '@/api/system'
import { pageRoles } from '@/api/system'

// ---------- 查询与表格 ----------
const query = reactive({ pageNum: 1, pageSize: 10, username: '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await api.pageUsers(query)
    list.value = data.records
    total.value = Number(data.total)
  } finally {
    loading.value = false
  }
}

// ---------- 新增 / 编辑 ----------
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref()
const form = reactive({ id: null, username: '', password: '', nickname: '', email: '', phone: '', status: 0 })
const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '长度 3-50', trigger: 'blur' }
  ]
}

function openCreate() {
  Object.assign(form, { id: null, username: '', password: '', nickname: '', email: '', phone: '', status: 0 })
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, { ...row, password: '' })
  dialogVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) {
      await api.updateUser(form)
    } else {
      await api.createUser(form)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除用户「${row.username}」吗？`, '提示', { type: 'warning' })
  await api.deleteUser(row.id)
  ElMessage.success('删除成功')
  load()
}

// ---------- 角色分配 ----------
const roleDialogVisible = ref(false)
const roleOptions = ref([])
const currentUserId = ref(null)
const currentUsername = ref('')
const selectedRoleIds = ref([])

async function openAssign(row) {
  currentUserId.value = row.id
  currentUsername.value = row.username
  selectedRoleIds.value = await api.getUserRoleIds(row.id)
  roleDialogVisible.value = true
}

function loadRoleOptions() {
  return pageRoles({ pageNum: 1, pageSize: 100 }).then((data) => {
    roleOptions.value = data.records
  })
}

async function saveRoles() {
  await api.assignRoles(currentUserId.value, selectedRoleIds.value)
  ElMessage.success('分配成功（权限缓存已即时失效）')
  roleDialogVisible.value = false
}

onMounted(() => {
  load()
  loadRoleOptions()
})
</script>

<template>
  <el-card>
    <!-- 搜索条 -->
    <div class="toolbar">
      <el-input v-model="query.username" placeholder="用户名" clearable style="width: 200px"
                @keyup.enter="load" @clear="load" />
      <el-button type="primary" @click="load">查询</el-button>
      <div class="spacer" />
      <el-button v-permi="'system:user:add'" type="primary" @click="openCreate">新增用户</el-button>
    </div>

    <el-table v-loading="loading" :data="list" border stripe>
      <el-table-column prop="username" label="用户名" width="140" />
      <el-table-column prop="nickname" label="昵称" width="120" />
      <el-table-column prop="email" label="邮箱" />
      <el-table-column prop="phone" label="手机号" width="130" />
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'success' : 'danger'">
            {{ row.status === 0 ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button v-permi="'system:user:update'" size="small" @click="openAssign(row)">分配角色</el-button>
          <el-button v-permi="'system:user:update'" size="small" @click="openEdit(row)">编辑</el-button>
          <el-button v-permi="'system:user:remove'" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination class="pager" v-model:current-page="query.pageNum" v-model:page-size="query.pageSize"
                   :total="total" layout="total, prev, pager, next, sizes" :page-sizes="[10, 20, 50]"
                   @current-change="load" @size-change="load" />

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑用户' : '新增用户'" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password
                    :placeholder="form.id ? '留空则不修改密码' : '6-20 位'" />
        </el-form-item>
        <el-form-item label="昵称"><el-input v-model="form.nickname" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="0">正常</el-radio>
            <el-radio :value="1">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 角色分配对话框 -->
    <el-dialog v-model="roleDialogVisible" :title="`分配角色：${currentUsername}`" width="480px">
      <el-select v-model="selectedRoleIds" multiple placeholder="选择角色（不选则清空授权）" style="width: 100%">
        <el-option v-for="r in roleOptions" :key="r.id" :label="`${r.roleName}（${r.roleKey}）`" :value="r.id" />
      </el-select>
      <template #footer>
        <el-button @click="roleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRoles">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 14px; align-items: center; }
.spacer { flex: 1; }
.pager { margin-top: 14px; justify-content: flex-end; }
</style>