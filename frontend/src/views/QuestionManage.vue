<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>题目管理</span>
          <div>
            <el-input v-model="query.keyword" placeholder="搜索题目" clearable style="width:200px;margin-right:10px"
                      @keyup.enter="loadData" />
            <el-select v-model="query.type" placeholder="题型" clearable style="width:120px;margin-right:10px">
              <el-option label="单选" value="SINGLE" /><el-option label="多选" value="MULTI" />
              <el-option label="判断" value="JUDGE" /><el-option label="简答" value="SHORT" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button type="success" @click="openCreate">新增题目</el-button>
            <el-button @click="openImport">批量导入</el-button>
          </div>
        </div>
      </template>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="type" label="题型" width="90">
          <template #default="{ row }"><el-tag size="small">{{ typeText(row.type) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="content" label="题目内容" min-width="300" show-overflow-tooltip />
        <el-table-column prop="difficulty" label="难度" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.difficulty === 'EASY' ? 'success' : row.difficulty === 'HARD' ? 'danger' : 'warning'">
              {{ difficultyText(row.difficulty) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="score" label="分值" width="70" />
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination style="margin-top:16px;justify-content:flex-end" background layout="total,prev,pager,next"
                     :total="total" v-model:current-page="query.current" v-model:page-size="query.size"
                     @current-change="loadData" />
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="editId ? '编辑题目' : '新增题目'" width="700px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="题型">
          <el-select v-model="form.type" style="width:160px">
            <el-option label="单选题" value="SINGLE" /><el-option label="多选题" value="MULTI" />
            <el-option label="判断题" value="JUDGE" /><el-option label="简答题" value="SHORT" />
          </el-select>
        </el-form-item>
        <el-form-item label="题目内容">
          <el-input v-model="form.content" type="textarea" :rows="3" placeholder="请输入题目内容" />
        </el-form-item>
        <template v-if="form.type !== 'SHORT'">
          <el-form-item label="选项">
            <div v-for="opt in form.options" :key="opt.key" style="display:flex;gap:8px;margin-bottom:8px;align-items:center;width:100%">
              <el-tag style="width:30px;text-align:center">{{ opt.key }}</el-tag>
              <el-input v-model="opt.text" :placeholder="'选项 ' + opt.key" />
            </div>
          </el-form-item>
          <el-form-item label="答案">
            <el-input v-model="form.answer" placeholder="如 A / AB / A,C" style="width:200px" />
          </el-form-item>
        </template>
        <template v-else>
          <el-form-item label="判分要点">
            <div v-for="(kp, i) in form.keyPoints" :key="i" style="display:flex;gap:8px;margin-bottom:8px">
              <el-input v-model="kp.point" placeholder="关键词/要点" style="flex:1" />
              <el-input-number v-model="kp.score" :min="1" :max="100" style="width:120px" />
              <el-button @click="form.keyPoints.splice(i,1)">删除</el-button>
            </div>
            <el-button @click="form.keyPoints.push({point:'',score:5})">添加要点</el-button>
          </el-form-item>
          <el-form-item label="参考答案"><el-input v-model="form.answer" type="textarea" :rows="2" /></el-form-item>
        </template>
        <el-form-item label="分值"><el-input-number v-model="form.score" :min="1" :max="100" /></el-form-item>
        <el-form-item label="难度">
          <el-select v-model="form.difficulty" style="width:160px">
            <el-option label="简单" value="EASY" /><el-option label="中等" value="MEDIUM" /><el-option label="困难" value="HARD" />
          </el-select>
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.categoryId" style="width:200px" placeholder="请选择分类">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="解析"><el-input v-model="form.analysis" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>

    <!-- 批量导入对话框 -->
    <el-dialog v-model="importVisible" title="批量导入题目" width="500px">
      <el-alert type="info" :closable="false" style="margin-bottom:16px"
                title="Excel 格式列：题型、题目内容、选项A/B/C/D、答案、分值、难度、分类" />
      <el-upload ref="uploadRef" :auto-upload="false" :limit="1" accept=".xlsx,.xls"
                 :file-list="fileList" style="text-align:center">
        <el-button type="primary">选择 Excel 文件</el-button>
      </el-upload>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importing" @click="handleImport">开始导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { questionApi } from '../api'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, type: '', keyword: '' })
const categories = ref([])
const dialogVisible = ref(false)
const editId = ref(null)
const form = reactive({ type: 'SINGLE', content: '', answer: '', options: [], keyPoints: [], score: 5, difficulty: 'MEDIUM', categoryId: null, analysis: '' })
const importVisible = ref(false)
const importing = ref(false)
const fileList = ref([])
const uploadRef = ref()

const typeText = t => ({ SINGLE: '单选', MULTI: '多选', JUDGE: '判断', SHORT: '简答' }[t] || t)
const difficultyText = d => ({ EASY: '简单', MEDIUM: '中等', HARD: '困难' }[d] || d)

const loadData = async () => {
  loading.value = true
  try {
    const res = await questionApi.page(query)
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

const resetForm = () => {
  editId.value = null
  Object.assign(form, { type: 'SINGLE', content: '', answer: '', options: [
    { key: 'A', text: '' }, { key: 'B', text: '' }, { key: 'C', text: '' }, { key: 'D', text: '' }
  ], keyPoints: [], score: 5, difficulty: 'MEDIUM', categoryId: null, analysis: '' })
}

const openCreate = () => { resetForm(); dialogVisible.value = true }
const openEdit = row => {
  resetForm()
  editId.value = row.id
  Object.assign(form, {
    type: row.type, content: row.content, answer: row.answer || '',
    options: row.options || [], keyPoints: [], score: row.score,
    difficulty: row.difficulty, categoryId: row.categoryId, analysis: row.analysis || ''
  })
  dialogVisible.value = true
}

const handleSave = async () => {
  const payload = { ...form, id: editId.value || undefined }
  if (editId.value) await questionApi.update(payload)
  else await questionApi.create(payload)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

const handleDelete = async row => {
  await ElMessageBox.confirm(`确定删除题目「${row.content.slice(0, 30)}...」吗？`, '提示', { type: 'warning' })
  await questionApi.remove(row.id)
  ElMessage.success('删除成功')
  loadData()
}

const openImport = () => { fileList.value = []; importVisible.value = true }
const handleImport = async () => {
  const files = uploadRef.value?.uploadFiles
  if (!files || !files.length) return ElMessage.warning('请选择文件')
  importing.value = true
  try {
    const count = await questionApi.import(files[0].raw)
    ElMessage.success(`成功导入 ${count} 条题目`)
    importVisible.value = false
    loadData()
  } finally { importing.value = false }
}

onMounted(async () => {
  loadData()
  categories.value = await questionApi.categories()
  resetForm()
})
</script>
