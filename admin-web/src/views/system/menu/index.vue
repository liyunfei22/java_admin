<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as api from '@/api/system'

const tree = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    tree.value = await api.getMenuTree()
  } finally {
    loading.value = false
  }
}

// 父菜单下拉数据源：树 + 根节点
const parentOptions = ref([])
function collectOptions(nodes, depth = 0) {
  const result = []
  for (const n of nodes) {
    result.push({ id: n.id, label: `${'　'.repeat(depth)}${n.menuName}` })
    if (n.children?.length) result.push(...collectOptions(n.children, depth + 1))
  }
  return result
}

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref()
const form = reactive({
  id: null, parentId: 0, menuName: '', menuType: 2, path: '',
  component: '', perms: '', icon: '', orderNum: 0, visible: 0, status: 0
})
const rules = {
  menuName: [{ required: true, message: '请输入菜单名称', trigger: 'blur' }],
  menuType: [{ required: true, message: '请选择类型', trigger: 'change' }]
}

function openCreate(parent) {
  Object.assign(form, {
    id: null, parentId: parent?.id ?? 0, menuName: '', menuType: 2, path: '',
    component: '', perms: '', icon: '', orderNum: 0, visible: 0, status: 0
  })
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, { ...row, menuType: Number(row.menuType) })
  dialogVisible.value = true
}

async function save() {
  await formRef.value.validate()
  if (form.id && form.id === form.parentId) {
    ElMessage.warning('父级不能是自身')
    return
  }
  saving.value = true
  try {
    form.id ? await api.updateMenu(form) : await api.createMenu(form)
    ElMessage.success('保存成功（权限缓存已全量失效）')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除「${row.menuName}」吗？含子菜单时会被拒绝。`, '提示', { type: 'warning' })
  await api.deleteMenu(row.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(async () => {
  await load()
  parentOptions.value = [{ id: 0, label: '根目录' }, ...collectOptions(tree.value)]
})
</script>

<template>
  <el-card>
    <div class="toolbar">
      <el-button type="primary" @click="load">刷新</el-button>
      <el-button v-permi="'system:menu:add'" type="primary" @click="openCreate(null)">新增根菜单</el-button>
      <span class="tip">按钮级权限点：菜单类型选「按钮」，perms 填与后端 @PreAuthorize 一致的权限码（如 system:user:add）</span>
    </div>

    <el-table v-loading="loading" :data="tree" row-key="id" :tree-props="{ children: 'children' }" border>
      <el-table-column prop="menuName" label="菜单名称" width="200" />
      <el-table-column prop="menuType" label="类型" width="80">
        <template #default="{ row }">
          <el-tag :type="['', 'warning', 'primary', 'info'][row.menuType]">
            {{ ['', '目录', '菜单', '按钮'][row.menuType] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="path" label="路由" width="110" />
      <el-table-column prop="component" label="组件" width="170" />
      <el-table-column prop="perms" label="权限标识" />
      <el-table-column prop="orderNum" label="排序" width="70" />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.menuType !== 3" v-permi="'system:menu:add'" size="small"
                     @click="openCreate(row)">新增下级</el-button>
          <el-button v-permi="'system:menu:update'" size="small" @click="openEdit(row)">编辑</el-button>
          <el-button v-permi="'system:menu:remove'" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑菜单' : '新增菜单'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="父级">
          <el-select v-model="form.parentId" style="width: 100%">
            <el-option v-for="p in parentOptions" :key="p.id" :label="p.label" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜单名称" prop="menuName"><el-input v-model="form.menuName" /></el-form-item>
        <el-form-item label="类型" prop="menuType">
          <el-radio-group v-model="form.menuType">
            <el-radio :value="1">目录</el-radio>
            <el-radio :value="2">菜单</el-radio>
            <el-radio :value="3">按钮</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.menuType !== 3" label="路由"><el-input v-model="form.path" /></el-form-item>
        <el-form-item v-if="form.menuType === 2" label="组件">
          <el-input v-model="form.component" placeholder="如 system/user/index" />
        </el-form-item>
        <el-form-item v-if="form.menuType !== 1" label="权限标识">
          <el-input v-model="form.perms" placeholder="如 system:user:add" />
        </el-form-item>
        <el-form-item label="图标"><el-input v-model="form.icon" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.orderNum" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 14px; align-items: center; }
.tip { color: #909399; font-size: 12px; }
</style>