<template>
  <el-dialog
    :visible.sync="innerVisible"
    :title="dialogTitle"
    width="800px"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      :disabled="isDetail"
      label-width="120px"
      class="data-source-form"
    >
      <div class="form-grid">
        <div class="form-row">
          <el-form-item label="数据库标题" prop="dsName">
            <el-input
              v-model.trim="formData.dsName"
              :maxlength="100"
              clearable
              placeholder="请输入数据库标题"
              class="form-item-content"
              :disabled="isDetail"
            />
          </el-form-item>
        </div>

        <div class="form-row">
          <el-form-item label="数据库类型" prop="dbType">
            <el-select
              v-model="formData.dbType"
              placeholder="请选择数据库类型"
              class="form-item-content"
              :disabled="isDetail"
              clearable
            >
              <el-option
                v-for="item in databaseList"
                :key="item.dictValue"
                :label="item.dictLabel"
                :value="item.dictValue"
              />
            </el-select>
          </el-form-item>
        </div>

        <div class="form-row">
          <el-form-item label="连接驱动类" prop="driverClass">
            <el-input
              v-model="formData.driverClass"
              placeholder="请输入连接驱动类"
              class="form-item-content"
              :disabled="isDetail"
            />
          </el-form-item>
        </div>

        <div class="form-row">
          <el-form-item label="数据库URL" prop="jdbcUrl">
            <el-input
              v-model.trim="formData.jdbcUrl"
              :maxlength="500"
              clearable
              type="textarea"
              placeholder="请输入数据库URL地址"
              class="full-width-input"
              :disabled="isDetail"
            />
          </el-form-item>
        </div>

        <div class="form-row">
          <el-form-item label="数据库用户名" prop="username">
            <el-input
              v-model.trim="formData.username"
              :maxlength="100"
              clearable
              :placeholder="
                isDetail && !formData.username
                  ? '无'
                  : '请输入数据库用户名'
              "
              class="form-item-content"
              :disabled="isDetail"
            />
          </el-form-item>
        </div>

        <div class="form-row">
          <el-form-item label="数据库密码" prop="password">
            <el-input
              v-model.trim="formData.password"
              :maxlength="50"
              clearable
              type="password"
              :placeholder="isDetail ? '无' : '请输入数据库密码'"
              class="form-item-content"
              :disabled="isDetail"
            />
          </el-form-item>
        </div>

        <div class="form-row">
          <el-form-item label="描述" prop="remark">
            <el-input
              v-model.trim="formData.remark"
              :maxlength="500"
              clearable
              type="textarea"
              :placeholder="isDetail ? '无' : '请输入描述'"
              class="full-width-input"
              :disabled="isDetail"
            />
          </el-form-item>
        </div>
      </div>

      <template v-if="isDetail">
        <el-form-item label="创建人" prop="creator">
          {{ formData.creator ? formData.creator : "" }}
        </el-form-item>
        <el-form-item label="创建时间" prop="createTime">
          {{ formData.createTime ? formData.createTime : "" }}
        </el-form-item>
      </template>
    </el-form>

    <div class="action-buttons">
      <template v-if="!isDetail">
        <el-button type="primary" @click="handleTestConnection">连通测试</el-button>
        <el-button type="primary" @click="handleSubmit">提交</el-button>
      </template>
      <el-button @click="handleCancel">{{ isDetail ? "关闭" : "取消" }}</el-button>
    </div>
  </el-dialog>
</template>

<script>
import { encryptedCode } from "@/utils/sm4";
import {
  testDataSourceApi,
  addDataSourceApi,
  updateDataSourceApi
} from "../api";

export default {
  name: "AddEdit",
  props: {
    visible: {
      type: Boolean,
      default: false
    },
    initialData: {
      type: Object,
      default: function() {
        return {};
      }
    },
    isEdit: {
      type: Boolean,
      default: false
    },
    isDetail: {
      type: Boolean,
      default: false
    },
    databaseList: {
      type: Array,
      default: function() {
        return [];
      }
    }
  },
  data() {
    return {
      formData: this.initFormData(),
      rules: {
        driverClass: [{ required: true, message: "请输入连接驱动类", trigger: "blur" }],
        dsName: [{ required: true, message: "请输入数据库标题", trigger: "blur" }],
        dbType: [{ required: true, message: "请选择数据库类型", trigger: "change" }],
        username: [{ required: true, message: "请输入数据库用户名", trigger: "blur" }],
        password: [{ required: true, message: "请输入数据库密码", trigger: "blur" }],
        jdbcUrl: [{ required: true, message: "请输入数据库URL地址", trigger: "blur" }]
      }
    };
  },
  computed: {
    innerVisible: {
      get() {
        return this.visible;
      },
      set(val) {
        this.$emit("update:visible", val);
      }
    },
    dialogTitle() {
      if (this.isDetail) return "数据源详情";
      if (this.isEdit) return "编辑数据源";
      return "新建数据源";
    }
  },
  watch: {
    initialData: {
      handler(newVal) {
        if (newVal && Object.keys(newVal).length > 0) {
          this.formData = { ...this.initFormData(), ...newVal };
        } else {
          this.resetForm();
        }
      },
      immediate: true,
      deep: true
    },
    visible(val) {
      // 弹窗关闭时，顺带把表单清理干净
      if (!val) {
        this.resetForm();
      }
    }
  },
  methods: {
    initFormData() {
      return {
        dsName: "",
        dbType: "",
        username: "",
        password: "",
        jdbcUrl: "",
        id: "",
        driverClass: "",
        remark: "",
        createTime: "",
        creator: ""
      };
    },

    resetForm() {
      this.formData = this.initFormData();
      this.$nextTick(() => {
        if (this.$refs.formRef) {
          this.$refs.formRef.resetFields();
          this.$refs.formRef.clearValidate();
        }
      });
    },

    handleTestConnection() {
      if (!this.$refs.formRef) return;
      this.$refs.formRef.validate(async valid => {
        if (!valid) return;

        const params = {
          driverClass: this.formData.driverClass,
          encrypt: 1,
          jdbcUrl: this.formData.jdbcUrl,
          password: encryptedCode(this.formData.password),
          username: encryptedCode(this.formData.username)
        };

        try {
          const res = await testDataSourceApi(params);
          if (res && res.code === 200) {
            this.$message.success("测试连接成功");
          }
        } catch (e) {
          // eslint-disable-next-line no-console
          console.error("测试连接失败", e);
        }
      });
    },

    handleSubmit() {
      if (!this.$refs.formRef) return;
      this.$refs.formRef.validate(async valid => {
        if (!valid) return;

        const params = {
          ...this.formData,
          encrypt: 1,
          password: encryptedCode(this.formData.password),
          username: encryptedCode(this.formData.username)
        };

        const api = this.isEdit ? updateDataSourceApi : addDataSourceApi;
        try {
          const res = await api(params);
          if (res && res.code === 200) {
            this.$message.success(this.isEdit ? "编辑成功" : "新增成功");
            this.$emit("success");
            this.handleClose();
          }
        } catch (e) {
          // eslint-disable-next-line no-console
          console.error("提交失败", e);
        }
      });
    },

    handleCancel() {
      this.handleClose();
    },

    handleClose() {
      this.resetForm();
      this.$nextTick(() => {
        this.innerVisible = false;
      });
    }
  }
};
</script>

<style scoped>
.data-source-form {
  padding: 0 20px;
}

.form-grid {
  display: flex;
  flex-direction: column;
}

.form-row {
  grid-template-columns: repeat(2, 1fr);
  gap: 24px;
}

.form-item-content {
  width: 100%;
}

.form-row + .form-row {
  margin-top: 8px;
}

.full-width-input {
  width: 100%;
}

.action-buttons {
  margin-top: 32px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.el-select {
  width: 100%;
}

/deep/ .el-dialog__body {
  padding: 20px 25px;
}

.el-form-item__label {
  padding-right: 16px;
  color: #606266;
}
</style>
