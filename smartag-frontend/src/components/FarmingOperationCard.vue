<template>
  <el-card class="farming-card" shadow="hover">
    <template #header>
      <div class="card-header">
        <span>农事操作记录</span>

        <div v-if="canAdd">
            <el-button type="primary" @click="openAssign">
                <el-icon class="el-icon--left"><Position /></el-icon>
                指派农事
            </el-button>
            <el-button type="success" @click="openAdd">
                <el-icon class="el-icon--left"><Plus /></el-icon>
                新增农事
            </el-button>
        </div>
      </div>
    </template>

    <!-- 表格 -->
    <el-table :data="records" stripe size="default" v-loading="loading" row-class-name="farming-row">
      <el-table-column prop="operationTime" label="时间" width="180">
        <template #default="scope">
            <span class="table-text">{{ formatTime(scope.row.operationTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="greenhouseId" label="大棚编号" width="100">
        <template #default="scope">
           <span class="table-text">{{ scope.row.greenhouseId }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="greenhouseName" label="大棚名称">
         <template #default="scope">
           <span class="table-text">{{ scope.row.greenhouseName }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="operationName" label="农事名称">
         <template #default="scope">
           <span class="table-text">{{ scope.row.operationName }}</span>
        </template>
      </el-table-column>
      <el-table-column label="图片" width="100">
        <template #default="scope">
             <div class="image-wrapper">
                 <el-image 
                    v-if="scope.row.imageUrl" 
                    :src="getImageUrl(scope.row.imageUrl)" 
                    :preview-src-list="[getImageUrl(scope.row.imageUrl)]"
                    :preview-teleported="true"
                    :z-index="9999"
                    class="table-image"
                    fit="cover" 
                 >
                 </el-image>
                 <span v-else class="no-image">无图片</span>
             </div>
        </template>
      </el-table-column>
      <el-table-column prop="cropName" label="作物" width="120">
         <template #default="scope">
           <span class="table-text">{{ scope.row.cropName }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="userName" label="操作人" width="120">
         <template #default="scope">
           <span class="table-text">{{ scope.row.userName }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="assignerName" label="指派人" width="120">
         <template #default="scope">
           <span class="table-text">{{ scope.row.assignerName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="deadline" label="截止日期" width="180">
        <template #default="scope">
            <span v-if="scope.row.deadline" class="deadline-text">
                {{ formatTime(scope.row.deadline) }}
            </span>
            <span v-else class="table-text">-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" v-if="canDelete || canEdit">
        <template #default="scope">
            <!-- 编辑按钮：任何人都可以看到，但只能编辑自己被指派的任务或自己创建的？
                 根据需求：普通用户要给按钮可以编辑（填写、修改）被指派的任务。
                 管理员和超级管理员要给编辑、删除按钮。
            -->
            <el-button 
                type="primary" 
                link 
                size="small" 
                @click="openEdit(scope.row)"
                v-if="checkEditPermission(scope.row)"
            >
                编辑
            </el-button>
            <el-popconfirm title="确定删除该记录吗？" @confirm="handleDelete(scope.row)" v-if="canDelete">
                <template #reference>
                    <el-button type="danger" link size="small">删除</el-button>
                </template>
            </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pager">
      <el-pagination background layout="prev, pager, next" :total="total" :page-size="query.pageSize"
        @current-change="handlePageChange" />
    </div>

    <!-- 新增/指派弹窗 -->
    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="500px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="农事名称">
          <el-input v-model="form.operationName" />
        </el-form-item>

        <el-form-item label="农事时间" v-if="!isAssignMode">
          <el-date-picker v-model="form.operationTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" />
        </el-form-item>

        <el-form-item label="截止日期" v-if="isAssignMode">
            <el-date-picker v-model="form.deadline" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="完成截止时间"/>
        </el-form-item>

        <el-form-item label="指派给" v-if="isAssignMode">
            <el-select v-model="form.assignedUserId" placeholder="选择操作人" style="width: 100%">
                <el-option v-for="user in userList" :key="user.userId" :label="user.userName" :value="user.userId" />
            </el-select>
        </el-form-item>

        <el-form-item label="详细说明">
          <el-input v-model="form.operationDetails" type="textarea" />
        </el-form-item>

        <el-form-item label="现场照片" v-if="!isAssignMode">
            <el-upload
                class="avatar-uploader"
                action="/api/common/upload"
                :headers="uploadHeaders"
                :show-file-list="false"
                :on-success="handleAvatarSuccess"
                :on-error="handleAvatarError"
                :before-upload="beforeAvatarUpload">
                <img v-if="form.imageUrl" :src="getImageUrl(form.imageUrl)" class="avatar" style="width: 100px; height: 100px; object-fit: cover;" />
                <el-icon v-else class="avatar-uploader-icon" style="font-size: 28px; border: 1px dashed #d9d9d9; padding: 30px;"><Plus /></el-icon>
            </el-upload>
        </el-form-item>

      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">
          提交
        </el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script>
import { ElMessage } from 'element-plus'
import { Plus, Position } from '@element-plus/icons-vue'

export default {
  name: 'FarmingOperationCard',
  components: { Plus, Position },
  props: {
    greenhouseId: {
      type: Number,
      required: true
    },
    userInfo: {
      type: Object,
      default: null
    }
  },

  data() {
    return {
      loading: false,
      records: [],
      total: 0,
      userList: [], // 用户列表用于指派

      query: {
        greenhouseId: null,
        page: 1,
        pageSize: 10
      },

      dialogVisible: false,
      isAssignMode: false, // 是否为指派模式
      isEditMode: false, // 是否为编辑模式
      currentId: null, // 当前编辑的记录ID
      taskId: null, // 任务ID（用于完成任务）
      form: {
        greenhouseId: null,
        operationName: '',
        operationDetails: '',
        operationTime: '',
        imageUrl: '',
        assignedUserId: '',
        deadline: ''
      }
    }
  },

  computed: {
    canAdd() {
      // 允许所有登录用户添加农事记录
      return !!this.userInfo
    },
    canDelete() {
        // 管理员(2)和超级管理员(1)可以删除
        return this.userInfo && (this.userInfo.userLevel === 1 || this.userInfo.userLevel === 2)
    },
    canEdit() {
        // 用于控制列是否显示，只要有权限编辑至少一行就显示
        // 简单起见，所有登录用户都显示该列
        return !!this.userInfo
    },
    dialogTitle() {
        if (this.isEditMode) return '编辑农事记录'
        if (this.taskId) return '完成指派任务'
        return this.isAssignMode ? '指派农事任务' : '新增农事记录'
    },
    uploadHeaders() {
        const token = localStorage.getItem('token')
        // 后端 JwtAuthenticationFilter 只识别 Authorization: Bearer <token>
        return { Authorization: token ? `Bearer ${token}` : '' }
    }
  },

  watch: {
    greenhouseId: {
      immediate: true,
      handler(val) {
        this.query.greenhouseId = val
        this.loadData()
      }
    }
  },

  methods: {
    formatLocalDateTime(date) {
        const pad = (n) => String(n).padStart(2, '0')
        return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate()) +
            ' ' + pad(date.getHours()) + ':' + pad(date.getMinutes()) + ':' + pad(date.getSeconds())
    },
    async loadData() {
      this.loading = true
      try {
        const res = await this.$http.post(
          '/farming/page',
          this.query
        )
        if (res.data.code === 1) {
          this.records = res.data.data.records
          this.total = res.data.data.total
        } else {
          ElMessage.error(res.data.msg)
        }
      } finally {
        this.loading = false
      }
    },

    async fetchUserList() {
        if (this.userList.length > 0) return
        try {
            const res = await this.$http.get('/user/list')
            if (res.data.code === 1) {
                this.userList = res.data.data
            }
        } catch(e) {
            console.error('获取用户列表失败', e)
        }
    },

    handlePageChange(page) {
      this.query.page = page
      this.loadData()
    },

    resetForm() {
        this.taskId = null
        this.currentId = null
        this.isEditMode = false
        this.form = {
            greenhouseId: this.greenhouseId,
            operationName: '',
            operationDetails: '',
            operationTime: this.formatLocalDateTime(new Date()),
            imageUrl: '',
            assignedUserId: '',
            deadline: ''
        }
    },

    openEdit(row) {
        this.isAssignMode = false
        this.isEditMode = true
        this.currentId = row.id
        this.taskId = row.taskId // 如果是关联任务的记录，保留taskId
        
        // 填充表单
        this.form = {
            greenhouseId: row.greenhouseId,
            operationName: row.operationName,
            operationDetails: row.operationDetails,
            operationTime: row.operationTime,
            imageUrl: row.imageUrl,
            assignedUserId: row.assignedUserId, // 注意：如果后端返回字段名不同需调整
            deadline: row.deadline
        }
        
        // 如果是指派任务，且当前用户是普通用户，可能需要限制某些字段？
        // 暂时全部回显，视后端 update 接口处理
        
        this.dialogVisible = true
    },

    openAdd() {
      this.isAssignMode = false
      this.resetForm()
      this.dialogVisible = true
    },

    openAssign() {
        this.isAssignMode = true
        this.resetForm()
        this.form.operationTime = this.formatLocalDateTime(new Date())
        this.fetchUserList()
        this.dialogVisible = true
    },

    openComplete(taskId, operationName, operationDetails) {
        this.isAssignMode = false
        this.resetForm()
        this.taskId = taskId
        this.form.operationName = operationName
        this.form.operationDetails = operationDetails || ''
        this.dialogVisible = true
    },

    async submitForm() {
      if (!this.form.operationName) {
          ElMessage.warning('请输入农事名称')
          return
      }
      if (this.isAssignMode) {
          if (!this.form.deadline) {
               ElMessage.warning('请选择截止日期')
               return
          }
          if (!this.form.assignedUserId) {
               ElMessage.warning('请选择指派人员')
               return
          }
      }
      if (this.taskId && !this.form.imageUrl) {
          ElMessage.warning('完成任务必须上传现场照片')
          return
      }

      const payload = { ...this.form }
      if (this.taskId) {
          payload.taskId = this.taskId
      }
      if (this.currentId) {
          payload.id = this.currentId
      }
      if (!payload.operationTime) payload.operationTime = null
      if (!payload.deadline) payload.deadline = null
      if (!payload.imageUrl) payload.imageUrl = null

      const res = await this.$http.post(
        this.isEditMode ? '/farming/update' : '/farming/add',
        payload
      )
      
      if (res.data.code === 1) {
        ElMessage.success(this.isEditMode ? '修改成功' : (this.taskId ? '任务已完成' : (this.isAssignMode ? '指派成功' : '添加成功')))
        this.dialogVisible = false
        this.loadData()
        // 如果是完成任务，清空URL参数
        if (this.taskId) {
            this.$router.replace({ query: {} })
        }
      } else {
        ElMessage.error(res.data.msg)
      }
    },

    handleAvatarSuccess(res, file) {
        if (res.code === 1) {
            this.form.imageUrl = res.data
        } else {
            ElMessage.error('图片上传失败: ' + res.msg)
        }
    },
    handleAvatarError(err, file, fileList) {
        console.error('上传出错:', err)
        ElMessage.error('图片上传出错，请稍后重试')
    },
    beforeAvatarUpload(file) {
        const isJPG = file.type === 'image/jpeg' || file.type === 'image/png';
        const isLt2M = file.size / 1024 / 1024 < 2;

        if (!isJPG) {
          ElMessage.error('上传头像图片只能是 JPG/PNG 格式!');
        }
        if (!isLt2M) {
          ElMessage.error('上传头像图片大小不能超过 2MB!');
        }
        return isJPG && isLt2M;
    },
    getImageUrl(path) {
        if (!path) return ''
        if (path.startsWith('http')) return path
        return path
    },
    formatTime(timeStr) {
        if (!timeStr) return ''
        return timeStr.replace('T', ' ')
    },
    async handleDelete(row) {
        try {
            const res = await this.$http.delete('/farming/delete', {
                params: { id: row.id }
            })
            if (res.data.code === 1) {
                ElMessage.success('删除成功')
                this.loadData()
            } else {
                ElMessage.error(res.data.msg)
            }
        } catch (e) {
            ElMessage.error('删除失败')
        }
    },
    checkEditPermission(row) {
        if (!this.userInfo) return false
        // 管理员和超级管理员可以编辑所有
        if (this.userInfo.userLevel === 1 || this.userInfo.userLevel === 2) {
            return true
        }
        // 普通用户只能编辑操作人是自己的记录
        // 注意：row.userId 是字符串，userInfo.userId 也是字符串(根据DB定义)
        // 确保类型一致
        return row.userId == this.userInfo.userId
    }
  }
}
</script>

<style scoped>
.farming-card {
  border-radius: 12px;
  border: none;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -1px rgba(0, 0, 0, 0.06);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
  color: #374151;
  font-size: 16px;
}

.pager {
  margin-top: 20px;
  text-align: right;
  padding-bottom: 10px;
}

.avatar-uploader .el-upload {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
}
.avatar-uploader .el-upload:hover {
  border-color: #409eff;
}
.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 100px;
  height: 100px;
  text-align: center;
}
.avatar {
  width: 100px;
  height: 100px;
  display: block;
}

/* 表格样式优化 */
:deep(.el-table__row) {
    height: 60px; /* 固定行高 */
}

:deep(.el-table__cell) {
    padding: 8px 0 !important;
}

.table-text {
    font-size: 15px; /* 增大字号 */
    color: #606266;
    line-height: 1.5;
}

.deadline-text {
    font-size: 15px;
    color: #e6a23c;
    font-weight: 500;
}

.image-wrapper {
    height: 40px;
    display: flex;
    align-items: center;
}

.table-image {
    width: 50px; 
    height: 40px;
    border-radius: 4px;
    cursor: pointer;
    transition: transform 0.2s;
}

.table-image:hover {
    transform: scale(1.1);
}

.no-image {
    color: #909399;
    font-size: 13px;
    font-style: italic;
}
</style>
