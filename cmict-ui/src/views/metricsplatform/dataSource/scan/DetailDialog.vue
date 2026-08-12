<template>
  <div>
    <el-dialog
      title="对象详情"
      :visible.sync="dialogVisible"
      width="900px"
      append-to-body
      @open="loadDetail"
    >
      <div v-loading="loading">
        <div class="section-header">
          <span class="section-title">基础信息</span>
          <el-button type="text" @click="openObjectEdit">编辑</el-button>
        </div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="资源名称">
            {{ detail.resourceName || detail.tableName || "-" }}
          </el-descriptions-item>
          <el-descriptions-item label="ID">{{ detail.id || "-" }}</el-descriptions-item>
          <el-descriptions-item label="表描述" :span="2">
            {{ detail.tableComment || "-" }}
          </el-descriptions-item>
          <el-descriptions-item label="业务名称">{{ detail.label || "-" }}</el-descriptions-item>
          <el-descriptions-item label="类别">{{ detail.category || "-" }}</el-descriptions-item>
          <el-descriptions-item label="描述" :span="2">
            {{ detail.description || "-" }}
          </el-descriptions-item>
        </el-descriptions>

        <div class="section-header" style="margin-top: 20px">
          <span class="section-title">字段信息</span>
        </div>
        <el-table :data="properties" border size="small" max-height="360">
          <el-table-column prop="columnName" label="字段名" min-width="140" show-overflow-tooltip />
          <el-table-column prop="dataType" label="类型" width="110" show-overflow-tooltip />
          <el-table-column prop="description" label="描述" min-width="160" show-overflow-tooltip>
            <template slot-scope="scope">
              {{ scope.row.description || scope.row.columnComment || "-" }}
            </template>
          </el-table-column>
          <el-table-column prop="enumValues" label="枚举值" min-width="120" show-overflow-tooltip>
            <template slot-scope="scope">{{ scope.row.enumValues || "-" }}</template>
          </el-table-column>
          <el-table-column label="操作" width="80" fixed="right">
            <template slot-scope="scope">
              <el-button type="text" size="mini" @click="openPropertyEdit(scope.row)">
                编辑
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>

    <el-dialog title="编辑基础信息" :visible.sync="objectEditVisible" width="520px" append-to-body>
      <el-form ref="objectForm" :model="objectForm" label-width="90px">
        <el-form-item label="业务名称">
          <el-input v-model="objectForm.label" placeholder="请输入业务名称" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input
            v-model="objectForm.description"
            type="textarea"
            :rows="4"
            placeholder="请输入描述（后续 AI 分析可复用）"
          />
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="objectEditVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingObject" @click="saveObject">保存</el-button>
      </div>
    </el-dialog>

    <el-dialog title="编辑字段信息" :visible.sync="propertyEditVisible" width="520px" append-to-body>
      <el-form ref="propertyForm" :model="propertyForm" label-width="90px">
        <el-form-item label="字段名">
          <el-input v-model="propertyForm.columnName" disabled />
        </el-form-item>
        <el-form-item label="描述">
          <el-input
            v-model="propertyForm.description"
            type="textarea"
            :rows="3"
            placeholder="请补充字段描述"
          />
        </el-form-item>
        <el-form-item label="枚举值">
          <el-input
            v-model="propertyForm.enumValues"
            type="textarea"
            :rows="2"
            placeholder="如：红,橙,黄,蓝 或 JSON"
          />
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="propertyEditVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingProperty" @click="saveProperty">保存</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  getDataSourceObjectDetailApi,
  updateDataSourceObjectApi,
  updateDataSourceObjectPropertyApi
} from "../api";

export default {
  name: "DataSourceObjectDetailDialog",
  props: {
    visible: { type: Boolean, default: false },
    objectId: { type: [String, Number], default: null }
  },
  data() {
    return {
      loading: false,
      detail: {},
      properties: [],
      objectEditVisible: false,
      propertyEditVisible: false,
      savingObject: false,
      savingProperty: false,
      objectForm: { id: "", label: "", description: "" },
      propertyForm: {
        id: "",
        columnName: "",
        description: "",
        enumValues: ""
      }
    };
  },
  computed: {
    dialogVisible: {
      get() {
        return this.visible;
      },
      set(val) {
        this.$emit("update:visible", val);
      }
    }
  },
  methods: {
    async loadDetail() {
      if (!this.objectId) return;
      try {
        this.loading = true;
        const res = await getDataSourceObjectDetailApi({ id: String(this.objectId) });
        if (res && res.code === 200) {
          this.detail = res.data || {};
          this.properties = (res.data && res.data.properties) || [];
        }
      } catch (e) {
        console.error("加载详情失败", e);
      } finally {
        this.loading = false;
      }
    },
    openObjectEdit() {
      this.objectForm = {
        id: this.detail.id,
        label: this.detail.label || "",
        description: this.detail.description || ""
      };
      this.objectEditVisible = true;
    },
    openPropertyEdit(row) {
      this.propertyForm = {
        id: row.id,
        columnName: row.columnName || "",
        description: row.description || "",
        enumValues: row.enumValues || ""
      };
      this.propertyEditVisible = true;
    },
    async saveObject() {
      try {
        this.savingObject = true;
        const res = await updateDataSourceObjectApi({
          id: this.objectForm.id,
          label: this.objectForm.label,
          description: this.objectForm.description
        });
        if (res && res.code === 200) {
          this.$message.success("保存成功");
          this.objectEditVisible = false;
          await this.loadDetail();
          this.$emit("updated");
        } else if (res && (res.msg || res.message)) {
          this.$message.error(res.msg || res.message);
        }
      } catch (e) {
        console.error("保存基础信息失败", e);
      } finally {
        this.savingObject = false;
      }
    },
    async saveProperty() {
      try {
        this.savingProperty = true;
        const res = await updateDataSourceObjectPropertyApi({
          id: this.propertyForm.id,
          description: this.propertyForm.description,
          enumValues: this.propertyForm.enumValues
        });
        if (res && res.code === 200) {
          this.$message.success("保存成功");
          this.propertyEditVisible = false;
          await this.loadDetail();
          this.$emit("updated");
        } else if (res && (res.msg || res.message)) {
          this.$message.error(res.msg || res.message);
        }
      } catch (e) {
        console.error("保存字段信息失败", e);
      } finally {
        this.savingProperty = false;
      }
    }
  }
};
</script>

<style scoped lang="scss">
.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #1f2329;
}
</style>
