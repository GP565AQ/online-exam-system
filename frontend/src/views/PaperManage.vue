<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>试卷管理</span>
          <div>
            <el-input v-model="keyword" placeholder="搜索试卷" clearable style="width:200px;margin-right:10px" />
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button type="success" @click="openCreate">创建试卷</el-button>
          </div>
        </div>
      </template>
      <el-table :data="list" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="试卷名称" min-width="200" />
        <el-table-column prop="totalScore" label="总分" width="80" />
        <el-table-column prop="duration" label="时长(分)" width="90" />
        <el-table-column prop="createType" label="组卷方式" width="100">
          <template #default="{row}"><el-tag size="small">{{ row.createType === 'RANDOM' ? '随机组卷' : '手工组卷' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{row}"><el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '已发布' : '未发布' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{row}">
            <el-button type="primary" link @click="viewDetail(row)">查看</el-button>
            <el-button :type="row.status === 1 ? 'warning' : 'success'" link @click="toggleStatus(row)">
              {{ row.status === 1 ? '下架' : '发布' }}
            </el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="createVisible" title="创建试卷" width="750px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="试卷名称"><el-input v-model="form.name" placeholder="请输入试卷名称" /></el-form-item>
        <el-form-item label="考试时长"><el-input-number v-model="form.duration" :min="1" :max="300" /> 分钟</el-form-item>
        <el-form-item label="组卷方式">
          <el-radio-group v-model="form.createType">
            <el-radio-button value="MANUAL">手工组卷</el-radio-button>
            <el-radio-button value="RANDOM">随机组卷</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <template v-if="form.createType === 'MANUAL'">
          <el-form-item label="选择题目">
            <el-table :data="questionList" height="300" @selection-change="selected = $event" ref="qTable">
              <el-table-column type="selection" width="50" />
              <el-table-column prop="content" label="题目内容" show-overflow-tooltip />
              <el-table-column prop="score" label="分值" width="70" />
            </el-table>
            <el-pagination layout="prev,pager,next" :total="qTotal" v-model:current-page="qQuery.current" :page-size="20" @current-change="loadQuestions" />
          </el-form-item>
        </template>
        <template v-else>
          <el-form-item label="组卷规则">
            <div v-for="(rule, i) in form.rules" :key="i" style="display:flex;gap:8px;margin-bottom:8px;align-items:center">
              <el-select v-model="rule.categoryId" placeholder="分类" style="width:150px">
                <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
              <el-select v-model="rule.type" placeholder="题型" clearable style="width:120px">
                <el-option label="单选" value="SINGLE" /><el-option label="多选" value="MULTI" />
                <el-option label="判断" value="JUDGE" /><el-option label="简答" value="SHORT" />
              </el-select>
              <el-input-number v-model="rule.count" :min="1" placeholder="数量" style="width:120px" />
              <el-input-number v-model="rule.score" :min="1" placeholder="每题分" style="width:120px" />
              <el-button @click="form.rules.splice(i,1)">删除</el-button>
            </div>
            <el-button @click="form.rules.push({categoryId:null,type:'',count:5,score:5})">添加规则</el-button>
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCreate">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="试卷详情" width="800px">
      <div v-if="detail">
        <el-descriptions :column="2" border style="margin-bottom:16px">
          <el-descriptions-item label="试卷名称">{{ detail.name }}</el-descriptions-item>
          <el-descriptions-item label="总分">{{ detail.totalScore }}</el-descriptions-item>
          <el-descriptions-item label="时长">{{ detail.duration }} 分钟</el-descriptions-item>
          <el-descriptions-item label="题目数量">{{ detail.questions?.length || 0 }}</el-descriptions-item>
        </el-descriptions>
        <div v-for="(q,i) in detail.questions" :key="q.id" style="padding:12px;border-bottom:1px solid #eee">
          <p><strong>{{ i+1 }}. [{{ typeText(q.type) }}] {{ q.content }}</strong> <el-tag size="small">{{ q.score }}分</el-tag></p>
          <p v-if="q.options" style="color:#606266;margin-top:6px">{{ q.options.map(o => o.key + '. ' + o.text).join('　') }}</p>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { paperApi, questionApi } from '../api'

const loading = ref(false), list = ref([]), keyword = ref('')
const createVisible = ref(false), detailVisible = ref(false), detail = ref(null)
const form = reactive({ name: '', duration: 60, createType: 'MANUAL', questions: [], rules: [] })
const questionList = ref([]), qTotal = ref(0), selected = ref([])
const qQuery = reactive({ current: 1, size: 20, type: '', keyword: '' })
const categories = ref([])
const typeText = t => ({ SINGLE:'单选', MULTI:'多选', JUDGE:'判断', SHORT:'简答' }[t] || t)

const loadData = async () => {
  loading.value = true
  try { const res = await paperApi.page({ keyword: keyword.value }); list.value = res.records } finally { loading.value = false }
}
const loadQuestions = async () => {
  const res = await questionApi.page(qQuery)
  questionList.value = res.records; qTotal.value = res.total
}
const openCreate = () => {
  Object.assign(form, { name: '', duration: 60, createType: 'MANUAL', questions: [], rules: [{categoryId:null,type:'',count:5,score:5}] })
  selected.value = []; createVisible.value = true; loadQuestions()
}
const handleCreate = async () => {
  const payload = { ...form }
  if (form.createType === 'MANUAL') {
    payload.questions = selected.value.map(q => ({ questionId: q.id, score: q.score }))
  }
  await paperApi.create(payload)
  ElMessage.success('试卷创建成功'); createVisible.value = false; loadData()
}
const viewDetail = async row => { detail.value = await paperApi.detail(row.id); detailVisible.value = true }
const toggleStatus = async row => {
  await paperApi.status(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('状态已更新'); loadData()
}
const handleDelete = async row => {
  await ElMessageBox.confirm(`确定删除试卷「${row.name}」吗？`, '提示', { type:'warning' })
  await paperApi.remove(row.id); ElMessage.success('删除成功'); loadData()
}
onMounted(async () => { loadData(); categories.value = await questionApi.categories() })
</script>
