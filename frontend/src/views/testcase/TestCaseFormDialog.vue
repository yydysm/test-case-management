<template>
  <el-dialog
    v-model="visible"
    :title="isEdit ? '编辑用例' : '新增用例'"
    width="720px"
    draggable
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="90px"
      style="padding: 0 16px"
    >
      <!-- 第一行：项目 + 优先级 -->
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="所属项目" prop="projectId">
            <el-select
              v-model="form.projectId"
              placeholder="请选择项目"
              filterable
              style="width: 100%"
            >
              <el-option
                v-for="item in projectOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="优先级" prop="priority">
            <el-select v-model="form.priority" placeholder="请选择" style="width: 100%">
              <el-option label="低"   :value="1" />
              <el-option label="中"   :value="2" />
              <el-option label="高"   :value="3" />
              <el-option label="紧急" :value="4" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 用例名称 -->
      <el-form-item label="用例名称" prop="title">
        <el-input
          v-model="form.title"
          placeholder="请输入用例名称"
          maxlength="200"
          show-word-limit
          clearable
        />
      </el-form-item>

      <!-- 第二行：用例类型 + 状态 -->
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="用例类型" prop="caseType">
            <el-select v-model="form.caseType" placeholder="请选择" style="width: 100%">
              <el-option label="功能" :value="1" />
              <el-option label="性能" :value="2" />
              <el-option label="接口" :value="3" />
              <el-option label="UI"   :value="4" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="状态" prop="status">
            <el-select v-model="form.status" placeholder="请选择" style="width: 100%">
              <el-option label="草稿"   :value="1" />
              <el-option label="待评审" :value="2" />
              <el-option label="已通过" :value="3" />
              <el-option label="已废弃" :value="4" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 前置条件 -->
      <el-form-item label="前置条件" prop="precondition">
        <el-input
          v-model="form.precondition"
          type="textarea"
          :rows="3"
          placeholder="请描述测试前需满足的条件（环境、数据、权限等）"
          resize="none"
        />
      </el-form-item>

      <!-- 测试步骤 -->
      <el-form-item label="测试步骤" prop="steps">
        <div class="step-list">
          <div
            v-for="(step, idx) in stepList"
            :key="idx"
            class="step-item"
          >
            <span class="step-index">{{ idx + 1 }}</span>
            <el-input
              v-model="step.desc"
              placeholder="请输入操作步骤"
              clearable
              style="flex: 1"
            />
            <el-button
              :icon="Delete"
              circle
              size="small"
              type="danger"
              plain
              :disabled="stepList.length === 1"
              @click="removeStep(idx)"
            />
          </div>
          <el-button
            :icon="Plus"
            text
            type="primary"
            style="margin-top: 6px"
            @click="addStep"
          >添加步骤</el-button>
        </div>
      </el-form-item>

      <!-- 预期结果 -->
      <el-form-item label="预期结果" prop="expectedResult">
        <el-input
          v-model="form.expectedResult"
          type="textarea"
          :rows="4"
          placeholder="请描述执行用例后期望看到的结果"
          resize="none"
        />
      </el-form-item>

      <!-- 标签 -->
      <el-form-item label="标签">
        <el-input
          v-model="form.tags"
          placeholder="多个标签用逗号分隔，如：登录,冒烟"
          clearable
        />
      </el-form-item>

      <!-- 用例描述 -->
      <el-form-item label="用例描述">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="2"
          placeholder="可选，补充说明该用例的测试目的"
          resize="none"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="saving" @click="handleSave">
        {{ isEdit ? '保存修改' : '确认新增' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Delete } from '@element-plus/icons-vue'
import { createTestCaseApi, updateTestCaseApi } from '@/api/testcase'
import { getProjectListApi } from '@/api/project'

// ---- props / emits ----
const props = defineProps({
  modelValue: { type: Boolean, default: false },  // v-model 控制显示
  row:        { type: Object,  default: null },    // 编辑时传入行数据
  projectId:  { type: [Number, null], default: null }, // 列表当前选中的项目
})
const emit = defineEmits(['update:modelValue', 'saved'])

// ---- 显示控制 ----
const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val),
})
const isEdit = computed(() => !!props.row?.id)

// ---- 项目下拉 ----
const projectOptions = ref([])
async function loadProjects() {
  const res = await getProjectListApi({ current: 1, size: 1000 })
  projectOptions.value = res.records || []
}

// ---- 表单 ----
const formRef = ref()
const saving  = ref(false)

const defaultForm = () => ({
  projectId:      null,
  title:          '',
  description:    '',
  precondition:   '',
  steps:          '',
  expectedResult: '',
  priority:       2,
  caseType:       1,
  status:         1,
  tags:           '',
})

const form = reactive(defaultForm())

// ---- 步骤列表（将数组转为 JSON 字符串存储）----
const stepList = ref([{ desc: '' }])

function addStep()        { stepList.value.push({ desc: '' }) }
function removeStep(idx)  { stepList.value.splice(idx, 1) }

// ---- 校验规则 ----
const rules = {
  projectId:      [{ required: true, message: '请选择所属项目',  trigger: 'change' }],
  title:          [{ required: true, message: '请输入用例名称',  trigger: 'blur'   },
                   { max: 200,       message: '名称最多200个字', trigger: 'blur'   }],
  priority:       [{ required: true, message: '请选择优先级',    trigger: 'change' }],
  caseType:       [{ required: true, message: '请选择用例类型',  trigger: 'change' }],
  expectedResult: [{ required: true, message: '请填写预期结果',  trigger: 'blur'   }],
}

// ---- 监听 visible 打开时初始化表单 ----
watch(visible, async (val) => {
  if (val) {
    await loadProjects()
    formRef.value?.clearValidate()
    if (isEdit.value) {
      // 编辑模式：填充数据
      Object.assign(form, {
        projectId:      props.row.projectId,
        title:          props.row.title,
        description:    props.row.description || '',
        precondition:   props.row.precondition || '',
        steps:          props.row.steps || '',
        expectedResult: props.row.expectedResult || '',
        priority:       props.row.priority || 2,
        caseType:       props.row.caseType || 1,
        status:         props.row.status || 1,
        tags:           props.row.tags || '',
      })
      // 解析步骤 JSON
      try {
        const parsed = JSON.parse(props.row.steps || '[]')
        stepList.value = Array.isArray(parsed) && parsed.length
          ? parsed.map(d => ({ desc: d }))
          : [{ desc: '' }]
      } catch {
        stepList.value = [{ desc: props.row.steps || '' }]
      }
    } else {
      // 新增模式：重置表单
      Object.assign(form, defaultForm())
      if (props.projectId) form.projectId = props.projectId
      stepList.value = [{ desc: '' }]
    }
  }
})

// ---- 保存 ----
async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  // 将步骤数组序列化为 JSON
  form.steps = JSON.stringify(stepList.value.map(s => s.desc).filter(Boolean))

  saving.value = true
  try {
    if (isEdit.value) {
      await updateTestCaseApi(props.row.id, { ...form })
      ElMessage.success('用例更新成功')
    } else {
      await createTestCaseApi({ ...form })
      ElMessage.success('用例创建成功')
    }
    emit('saved')
    visible.value = false
  } finally {
    saving.value = false
  }
}

// ---- 关闭 ----
function handleClose() {
  visible.value = false
}
</script>

<style lang="scss" scoped>
.step-list {
  width: 100%;

  .step-item {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;

    .step-index {
      flex-shrink: 0;
      width: 24px;
      height: 24px;
      border-radius: 50%;
      background: #3b6cf4;
      color: #fff;
      font-size: 12px;
      font-weight: 600;
      display: flex;
      align-items: center;
      justify-content: center;
    }
  }
}
</style>
