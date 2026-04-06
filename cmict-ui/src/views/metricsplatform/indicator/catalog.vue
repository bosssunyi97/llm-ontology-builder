<template>
  <div class="app-container">
    <el-row :gutter="20">
      <!-- 左侧：目录树 -->
      <el-col :span="6">
        <el-card class="box-card" :body-style="{ padding: '12px' }">
          <div class="tree-toolbar">
            <el-input
              v-model="filterText"
              size="small"
              clearable
              placeholder="筛选目录名称"
              style="flex: 1"
            />
            <el-button size="small" type="primary" @click="openAddRoot">
              新建一级
            </el-button>
          </div>

          <div class="tree-actions">
            <el-button
              size="mini"
              type="primary"
              :disabled="!selectedNode"
              @click="openAddChild"
            >
              新建子级
            </el-button>
            <el-button
              size="mini"
              :disabled="!selectedNode"
              @click="openEdit"
            >
              编辑
            </el-button>
            <el-button
              size="mini"
              type="danger"
              :disabled="!selectedNode"
              @click="handleDelete"
            >
              删除
            </el-button>
            <el-button
              size="mini"
              :disabled="!selectedNode"
              @click="handleMove('UP')"
            >
              上移
            </el-button>
            <el-button
              size="mini"
              :disabled="!selectedNode"
              @click="handleMove('DOWN')"
            >
              下移
            </el-button>
          </div>

          <el-tree
            ref="treeRef"
            v-loading="treeLoading"
            class="catalog-tree"
            node-key="id"
            :data="treeData"
            :props="treeProps"
            :expand-on-click-node="false"
            :highlight-current="true"
            :filter-node-method="filterNode"
            default-expand-all
            @node-click="handleNodeClick"
          />
        </el-card>
      </el-col>

      <!-- 右侧：当前选中目录信息 + 子级列表 -->
      <el-col :span="18">
        <el-card class="box-card" :body-style="{ padding: '12px' }">
          <div class="panel-header">
            <div class="panel-title">
              <span class="title">主题目录管理</span>
              <span v-if="selectedNode" class="subtitle">
                当前：{{ selectedNode.catalogName }}
              </span>
              <span v-else class="subtitle">未选择目录（默认显示一级目录列表）</span>
            </div>
            <el-button size="small" @click="refreshTree">刷新</el-button>
          </div>

          <el-descriptions
            v-if="selectedNode"
            class="desc"
            :column="2"
            size="small"
            border
          >
            <el-descriptions-item label="目录名称">
              {{ selectedNode.catalogName }}
            </el-descriptions-item>
            <el-descriptions-item label="目录编码">
              {{ selectedNode.catalogCode || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="目录级别">
              {{ selectedNode.catalogRank || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="排序">
              {{ selectedNode.sort || '-' }}
            </el-descriptions-item>
          </el-descriptions>

          <div class="table-title">子级目录</div>
          <el-table
            v-loading="tableLoading"
            :data="tableData"
            border
            size="mini"
            style="width: 100%"
          >
            <el-table-column type="index" label="序号" width="60" />
            <el-table-column prop="catalogName" label="目录名称" min-width="160" />
            <el-table-column prop="catalogCode" label="目录编码" min-width="120" />
            <el-table-column prop="catalogRank" label="级别" width="80" />
            <el-table-column prop="sort" label="排序" width="80" />
            <el-table-column label="操作" width="220" fixed="right">
              <template slot-scope="scope">
                <el-button type="text" size="mini" @click="selectFromTable(scope.row)">
                  定位
                </el-button>
                <el-button type="text" size="mini" @click="openEdit(scope.row)">
                  编辑
                </el-button>
                <el-button
                  type="text"
                  size="mini"
                  style="color:#f56c6c"
                  @click="handleDelete(scope.row)"
                >
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <!-- 新建/编辑弹窗 -->
    <el-dialog
      :title="dialogTitle"
      :visible.sync="dialogOpen"
      width="560px"
      append-to-body
      @close="resetDialog"
    >
      <el-form
        ref="dialogFormRef"
        :model="dialogForm"
        :rules="dialogRules"
        label-width="100px"
      >
        <el-form-item label="上级目录" prop="parentId">
          <el-cascader
            v-model="dialogForm.parentPath"
            :options="cascaderOptions"
            :props="cascaderProps"
            clearable
            placeholder="不选则为一级目录"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="目录名称" prop="catalogName">
          <el-input v-model.trim="dialogForm.catalogName" maxlength="200" />
        </el-form-item>
        <el-form-item label="目录编码" prop="catalogCode">
          <el-input v-model.trim="dialogForm.catalogCode" maxlength="200" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model.trim="dialogForm.remark"
            type="textarea"
            :rows="3"
            maxlength="500"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="dialogOpen = false">取消</el-button>
        <el-button type="primary" :loading="dialogSubmitting" @click="submitDialog">
          确定
        </el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  getCatalogTreeApi,
  addCatalogApi,
  editCatalogApi,
  deleteCatalogApi,
  moveCatalogApi
} from "./catalogApi";

export default {
  name: "ThemeCatalog",
  data() {
    return {
      treeLoading: false,
      tableLoading: false,
      treeData: [],
      treeProps: {
        children: "children",
        label: "catalogName"
      },
      filterText: "",

      selectedNode: null,
      selectedId: null,
      tableData: [],

      dialogOpen: false,
      dialogTitle: "",
      dialogMode: "add", // add | edit
      dialogSubmitting: false,
      dialogForm: {
        id: null,
        parentId: 0,
        parentPath: [],
        catalogName: "",
        catalogCode: "",
        remark: ""
      },
      dialogRules: {
        catalogName: [{ required: true, message: "请输入目录名称", trigger: "blur" }]
      },

      cascaderProps: {
        value: "id",
        label: "catalogName",
        children: "children",
        emitPath: true,
        checkStrictly: true
      }
    };
  },
  computed: {
    cascaderOptions() {
      // 用树数据作为级联选择的 options
      return this.treeData || [];
    }
  },
  watch: {
    filterText(val) {
      if (this.$refs.treeRef) {
        this.$refs.treeRef.filter(val);
      }
    }
  },
  created() {
    this.refreshTree();
  },
  methods: {
    filterNode(value, data) {
      if (!value) return true;
      return (data.catalogName || "").indexOf(value) !== -1;
    },

    async refreshTree() {
      try {
        this.treeLoading = true;
        const res = await getCatalogTreeApi();
        if (res && res.code === 200) {
          this.treeData = res.data || [];

          // 选中态尽量保留
          if (this.selectedId) {
            this.$nextTick(() => {
              if (this.$refs.treeRef) {
                this.$refs.treeRef.setCurrentKey(this.selectedId);
                const node = this.$refs.treeRef.getCurrentNode();
                if (node) {
                  this.selectedNode = node;
                  this.tableData = node.children || [];
                }
              }
            });
          } else {
            // 默认右侧展示一级目录列表
            this.tableData = this.treeData || [];
          }
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("获取目录树失败", e);
      } finally {
        this.treeLoading = false;
      }
    },

    handleNodeClick(data) {
      this.selectedNode = data;
      this.selectedId = data.id;
      this.tableData = data.children || [];
    },

    selectFromTable(row) {
      if (!row || !row.id) return;
      this.selectedId = row.id;
      this.$nextTick(() => {
        if (this.$refs.treeRef) {
          this.$refs.treeRef.setCurrentKey(row.id);
          this.selectedNode = this.$refs.treeRef.getCurrentNode();
          if (this.selectedNode) {
            this.tableData = this.selectedNode.children || [];
          }
        }
      });
    },

    openAddRoot() {
      this.dialogMode = "add";
      this.dialogTitle = "新建一级目录";
      this.dialogOpen = true;
      this.dialogForm.id = null;
      this.dialogForm.parentPath = [];
      this.dialogForm.parentId = 0;
      this.dialogForm.catalogName = "";
      this.dialogForm.catalogCode = "";
      this.dialogForm.remark = "";
    },

    openAddChild() {
      if (!this.selectedNode) return;
      this.dialogMode = "add";
      this.dialogTitle = "新建子目录";
      this.dialogOpen = true;
      this.dialogForm.id = null;
      this.dialogForm.parentPath = this.findPathById(this.treeData, this.selectedNode.id);
      this.dialogForm.parentId = this.selectedNode.id;
      this.dialogForm.catalogName = "";
      this.dialogForm.catalogCode = "";
      this.dialogForm.remark = "";
    },

    openEdit(row) {
      const target = row || this.selectedNode;
      if (!target) return;
      this.dialogMode = "edit";
      this.dialogTitle = "编辑目录";
      this.dialogOpen = true;

      this.dialogForm.id = target.id;
      const pid = target.parentId || 0;
      this.dialogForm.parentPath = pid ? this.findPathById(this.treeData, pid) : [];
      this.dialogForm.parentId = pid;
      this.dialogForm.catalogName = target.catalogName || "";
      this.dialogForm.catalogCode = target.catalogCode || "";
      this.dialogForm.remark = target.remark || "";
    },

    resetDialog() {
      this.dialogSubmitting = false;
      if (this.$refs.dialogFormRef) {
        this.$refs.dialogFormRef.clearValidate();
      }
    },

    submitDialog() {
      if (!this.$refs.dialogFormRef) return;
      this.$refs.dialogFormRef.validate(async valid => {
        if (!valid) return;

        const path = this.dialogForm.parentPath || [];
        const parentId = path.length ? path[path.length - 1] : 0;

        const payload = {
          parentId: parentId === 0 ? null : parentId,
          catalogName: this.dialogForm.catalogName,
          catalogCode: this.dialogForm.catalogCode,
          remark: this.dialogForm.remark
        };

        try {
          this.dialogSubmitting = true;
          let res;
          if (this.dialogMode === "add") {
            res = await addCatalogApi(payload);
          } else {
            res = await editCatalogApi({
              id: this.dialogForm.id,
              ...payload
            });
          }

          if (res && res.code === 200) {
            this.$message.success(this.dialogMode === "add" ? "新建成功" : "编辑成功");
            this.dialogOpen = false;
            await this.refreshTree();
          }
        } catch (e) {
          // eslint-disable-next-line no-console
          console.error("提交目录失败", e);
        } finally {
          this.dialogSubmitting = false;
        }
      });
    },

    handleDelete(row) {
      const target = row || this.selectedNode;
      if (!target || !target.id) return;

      this.$confirm("确定删除该目录吗？", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      })
        .then(async () => {
          try {
            const res = await deleteCatalogApi({ idList: [Number(target.id)] });
            if (res && res.code === 200) {
              this.$message.success("删除成功");
              if (this.selectedId === target.id) {
                this.selectedId = null;
                this.selectedNode = null;
              }
              await this.refreshTree();
            }
          } catch (e) {
            // eslint-disable-next-line no-console
            console.error("删除目录失败", e);
          }
        })
        .catch(() => {
          this.$message.info("已取消删除");
        });
    },

    async handleMove(direction) {
      if (!this.selectedNode || !this.selectedNode.id) return;
      try {
        const res = await moveCatalogApi({
          id: Number(this.selectedNode.id),
          direction
        });
        if (res && res.code === 200) {
          this.$message.success("排序调整成功");
          await this.refreshTree();
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("调整排序失败", e);
      }
    },

    // 在树中查找某个 id 的路径（返回 id 数组，从根到该节点）
    findPathById(list, id) {
      const path = [];
      const dfs = (nodes, targetId) => {
        if (!nodes || !nodes.length) return false;
        for (let i = 0; i < nodes.length; i++) {
          const node = nodes[i];
          path.push(node.id);
          if (String(node.id) === String(targetId)) {
            return true;
          }
          if (node.children && node.children.length) {
            if (dfs(node.children, targetId)) {
              return true;
            }
          }
          path.pop();
        }
        return false;
      };
      dfs(list || [], id);
      return path;
    }
  }
};
</script>

<style scoped>
.tree-toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}

.tree-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 10px;
}

.catalog-tree {
  max-height: calc(100vh - 260px);
  overflow: auto;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-title {
  display: flex;
  flex-direction: column;
}

.title {
  font-size: 16px;
  font-weight: 600;
}

.subtitle {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
}

.desc {
  margin-bottom: 14px;
}

.table-title {
  margin: 8px 0;
  font-weight: 600;
}
</style>
