<template>
  <el-container class="layout">
    <el-aside :width="isCollapse ? '64px' : '220px'" class="aside">
      <div class="logo">
        <span v-if="!isCollapse">在线考试系统</span>
        <span v-else>考</span>
      </div>
      <el-menu :default-active="route.path" :collapse="isCollapse" router
               background-color="#001529" text-color="#bfcbd9" active-text-color="#409eff">
        <el-menu-item index="/dashboard"><el-icon><DataBoard /></el-icon><template #title>首页概览</template></el-menu-item>
        <el-menu-item v-if="isTeacher" index="/questions"><el-icon><Document /></el-icon><template #title>题目管理</template></el-menu-item>
        <el-menu-item v-if="isTeacher" index="/papers"><el-icon><Files /></el-icon><template #title>试卷管理</template></el-menu-item>
        <el-menu-item index="/exams"><el-icon><EditPen /></el-icon><template #title>在线考试</template></el-menu-item>
        <el-menu-item index="/scores"><el-icon><Trophy /></el-icon><template #title>成绩查询</template></el-menu-item>
        <el-menu-item index="/wrong-questions"><el-icon><Warning /></el-icon><template #title>错题本</template></el-menu-item>
        <el-menu-item v-if="isTeacher" index="/statistics"><el-icon><TrendCharts /></el-icon><template #title>数据统计</template></el-menu-item>
        <el-menu-item v-if="isTeacher" index="/users"><el-icon><User /></el-icon><template #title>用户管理</template></el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <el-icon class="collapse-btn" @click="isCollapse = !isCollapse">
          <Expand v-if="isCollapse" /><Fold v-else />
        </el-icon>
        <span class="breadcrumb">{{ route.meta.title || '首页' }}</span>
        <div class="user-info">
          <span>{{ store.realName || store.username }}</span>
          <el-tag size="small" type="info" style="margin-left:8px">{{ roleText }}</el-tag>
          <el-button type="text" @click="logout" style="margin-left:16px">退出</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed } from 'vue'
import { Warning } from '@element-plus/icons-vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../store'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const isCollapse = ref(false)
const isTeacher = computed(() => ['ADMIN', 'TEACHER'].includes(store.role))
const roleText = computed(() => ({ ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }[store.role] || '用户'))

const logout = () => {
  store.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout { height: 100vh; }
.aside { background: #001529; transition: width .3s; }
.logo { height: 60px; display: flex; align-items: center; justify-content: center; color: #fff; font-size: 18px; font-weight: bold; border-bottom: 1px solid #1f2d3d; }
.aside .el-menu { border-right: none; }
.header { background: #fff; display: flex; align-items: center; box-shadow: 0 1px 4px rgba(0,0,0,.08); }
.collapse-btn { font-size: 20px; cursor: pointer; }
.breadcrumb { margin-left: 16px; font-size: 16px; color: #303133; }
.user-info { margin-left: auto; display: flex; align-items: center; }
.main { background: #f0f2f5; padding: 20px; overflow-y: auto; }
</style>
