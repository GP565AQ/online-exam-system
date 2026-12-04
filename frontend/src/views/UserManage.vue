<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>用户管理</span>
          <el-button type="primary" @click="openCreate">新增{{ isAdmin ? '用户' : '学生' }}</el-button>
        </div>
      </template>
      <el-table :data="users" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" min-width="120" />
        <el-table-column prop="realName" label="姓名" min-width="120" />
        <el-table-column label="角色" width="100">
          <template #default="{row}">
            <el-tag size="small" :type="roleType(row.role)">{{ roleText(row.role) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="className" label="班级" min-width="120" />
        <el-table-column label="状态" width="90">
          <template #default="{row}">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="答题次数" width="110">
          <template #default="{row}">{{ row.attemptLimit || 3 }} 次/卷</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{row}">
            <el-button type="primary" link @click="openAttempt(row)">调整次数</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !users.length" description="暂无用户" />
    </el-card>

    <el-dialog v-model="createVisible" :title="isAdmin ? '新增用户' : '新增学生'" width="480px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="用户名"><el-input v-model="form.username" placeholder="登录账号" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="form.password" type="password" show-password placeholder="初始密码" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.role" :disabled="!isAdmin" style="width:100%">
            <el-option v-if="isAdmin" label="教师" value="TEACHER" />
            <el-option label="学生" value="STUDENT" />
          </el-select>
        </el-form-item>
        <el-form-item label="班级"><el-input v-model="form.className" /></el-form-item>
        <el-form-item label="答题次数">
          <el-input-number v-model="form.attemptLimit" :min="1" :max="100" />
          <span style="margin-left:8px;color:#909399">默认 3 次/卷</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" @click="submitCreate">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="attemptVisible" title="调整答题次数" width="420px">
      <p style="margin-top:0">
        用户：<strong>{{ current && (current.realName || current.username) }}</strong>
        <span style="color:#909399;margin-left:8px">当前 {{ current && (current.attemptLimit || 3) }} 次/卷</span>
      </p>
      <el-input-number v-model="newLimit" :min="1" :max="100" />
      <span style="margin-left:8px;color:#909399">次 / 每套试卷</span>
      <template #footer>
        <el-button @click="attemptVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAttempt">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'

const loading = ref(false)
const users = ref([])
const createVisible = ref(false)
const attemptVisible = ref(false)
const current = ref(null)
const newLimit = ref(3)
const form = reactive({ username: '', password: '', realName: '', role: 'STUDENT', className: '', attemptLimit: 3 })

const isAdmin = computed(() => localStorage.getItem('role') === 'ADMIN')
const roleText = r => ({ ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }[r] || r)
const roleType = r => ({ ADMIN: 'danger', TEACHER: 'warning', STUDENT: 'success' }[r] || 'info')

const loadData = async () => {
  loading.value = true
  try {
    users.value = await authApi.users()
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  Object.assign(form, { username: '', password: '', realName: '', role: 'STUDENT', className: '', attemptLimit: 3 })
  createVisible.value = true
}

const submitCreate = async () => {
  if (!form.username || !form.password) {
    ElMessage.warning('用户名和密码不能为空')
    return
  }
  try {
    await authApi.createUser({ ...form })
    ElMessage.success('创建成功')
    createVisible.value = false
    loadData()
  } catch (e) { /* 错误信息由拦截器提示 */ }
}

const openAttempt = row => {
  current.value = row
  newLimit.value = row.attemptLimit || 3
  attemptVisible.value = true
}

const submitAttempt = async () => {
  try {
    await authApi.updateAttemptLimit(current.value.id, newLimit.value)
    ElMessage.success('答题次数已更新')
    attemptVisible.value = false
    loadData()
  } catch (e) { /* 错误信息由拦截器提示 */ }
}

onMounted(loadData)
</script>
