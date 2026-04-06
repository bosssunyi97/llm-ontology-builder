<!-- 新增/编辑目录弹窗（Vue2 版） -->
<template>
  <el-dialog
    :title="editData ? '修改目录' : '新增目录'"
    :visible.sync="dialogVisible"
    width="500px"
    :close-on-click-modal="false"
    :destroy-on-close="true"
    append-to-body
  >
    <el-form ref="formRef" :model="formData" :rules="rules" label-width="90px">
      <el-form-item label="上级主题" prop="parentId" required>
        <el-select v-model="formData.parentId" placeholder="请选择上级主题" style="width:100%">
          <el-option label="无（顶级）" value="0" />
          <el-option
            v-for="item in flatDirectoryOptions"
            :key="item.id"
            :label="item.label"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="主题名称" prop="name" required>
        <el-input v-model.trim="formData.name" placeholder="请输入主题名称" maxlength="50" show-word-limit />
      </el-form-item>
      <el-form-item label="主题编码" prop="catalogCode" required>
        <el-input v-model.trim="formData.catalogCode" placeholder="请输入主题编码" maxlength="50" show-word-limit />
      </el-form-item>
      <el-form-item label="描述" prop="remark">
        <el-input v-model.trim="formData.remark" type="textarea" :rows="3" placeholder="请输入描述信息" maxlength="200" show-word-limit />
      </el-form-item>
    </el-form>
    <div slot="footer">
      <el-button @click="handleCancel">取消</el-button>
      <el-button type="primary" @click="handleConfirm">确定</el-button>
    </div>
  </el-dialog>
</template>

<script>
import { addDirectoryApi, editDirectoryApi } from "../api";

function flattenTree(list, result = []) {
  (list || []).forEach(node => {
    result.push(node);
    if (node.children) flattenTree(node.children, result);
  });
  return result;
}

export default {
  name: "AddDirectoryDialog",
  props: {
    visible: { type: Boolean, default: false },
    directoryTree: { type: Array, default: () => [] },
    editData: { type: Object, default: null }
  },
  data() {
    return {
      formData: {
        parentId: "0",
        name: "",
        catalogCode: "",
        remark: ""
      },
      rules: {
        parentId: [{ required: true, message: "请选择父级目录", trigger: "change" }],
        name: [{ required: true, message: "请输入目录名称", trigger: "blur" }],
        catalogCode: [{ required: true, message: "请输入主题编码", trigger: "blur" }]
      }
    };
  },
  computed: {
    dialogVisible: {
      get() { return this.visible; },
      set(val) { this.$emit("update:visible", val); }
    },
    flatDirectoryOptions() {
      return flattenTree(this.directoryTree);
    }
  },
  watch: {
    editData: {
      immediate: true,
      handler(newVal) {
        if (newVal) {
          this.formData.name = newVal.label || "";
          this.formData.catalogCode = newVal.catalogCode || "";
          this.formData.parentId = newVal.parentId || "0";
          this.formData.remark = newVal.remark || "";
        } else {
          this.formData = { parentId: "0", name: "", catalogCode: "", remark: "" };
        }
      }
    }
  },
  methods: {
    resetForm() {
      this.formData = { parentId: "0", name: "", catalogCode: "", remark: "" };
      this.$nextTick(() => { if (this.$refs.formRef) this.$refs.formRef.resetFields(); });
    },
    handleCancel() {
      this.resetForm();
      this.dialogVisible = false;
    },
    async handleConfirm() {
      try {
        await this.$refs.formRef.validate();
        const params = {
          catalogName: this.formData.name,
          catalogCode: this.formData.catalogCode,
          parentId: this.formData.parentId === "0" ? "" : this.formData.parentId,
          remark: this.formData.remark || ""
        };
        let res;
        if (this.editData) {
          res = await editDirectoryApi({ ...params, id: this.editData.id });
          if (res && res.code === 200) {
            this.$message.success("编辑目录成功");
            this.$emit("confirm");
            this.resetForm();
            this.dialogVisible = false;
          } else {
            this.$message.error((res && res.message) || "编辑目录失败");
          }
        } else {
          res = await addDirectoryApi(params);
          if (res && res.code === 200) {
            this.$message.success("目录创建成功");
            this.$emit("confirm");
            this.resetForm();
            this.dialogVisible = false;
          } else {
            this.$message.error((res && res.message) || "目录创建失败");
          }
        }
      } catch (e) {
        console.error("目录操作失败", e);
      }
    }
  }
};
</script>
