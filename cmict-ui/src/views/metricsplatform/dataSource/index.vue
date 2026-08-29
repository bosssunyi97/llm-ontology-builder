<template>
  <div class="app-container data-source">
    <el-card class="box-card">
      <div class="search-area">
        <div class="search-form">
          <div class="form-item">
            <span class="label">数据源标题：</span>
            <el-input
              v-model="searchForm.dsName"
              placeholder="请输入数据源标题"
              class="input-item"
              clearable
            />
          </div>
          <div class="form-item">
            <span class="label">数据源类型：</span>
            <el-select
              v-model="searchForm.dbType"
              placeholder="请选择数据源类型"
              class="input-item"
              style="width: 180px"
              clearable
            >
              <el-option
                v-for="item in databaseList"
                :key="item.dictValue"
                :label="item.dictLabel"
                :value="item.dictValue"
              />
            </el-select>
          </div>
          <div class="form-item">
            <el-button type="primary" @click="search">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
        </div>
      </div>
    </el-card>

    <el-card class="box-card" style="margin-top: 15px">
      <el-row :gutter="20" style="margin-bottom: 15px">
        <el-button type="primary" @click="add">新建</el-button>
        <el-button
          type="danger"
          :disabled="multipleSelect.length === 0"
          @click="delateMulti"
        >
          删除
        </el-button>
      </el-row>

      <el-row :gutter="20">
        <el-table
          ref="multipleTableRef"
          v-loading="loading"
          :data="tableData"
          :row-key="getRowKey"
          style="width: 100%"
          height="500"
          @selection-change="handleSelectionChange"
        >
          <el-table-column
            type="selection"
            width="55"
            :reserve-selection="true"
          />
          <el-table-column
            prop="dsName"
            label="数据源标题"
            show-overflow-tooltip
          />
          <el-table-column
            prop="dbType"
            label="数据库类型"
            show-overflow-tooltip
          />
          <el-table-column
            prop="jdbcUrl"
            label="地址"
            show-overflow-tooltip
          />
          <el-table-column
            prop="createTime"
            label="创建时间"
            show-overflow-tooltip
          />
          <el-table-column fixed="right" label="操作" width="450">
            <template slot-scope="scope">
              <el-button
                type="text"
                size="mini"
                @click.prevent="detail(scope.row)"
              >
                详情
              </el-button>
              <el-button
                type="text"
                size="mini"
                @click.prevent="edit(scope.row)"
              >
                编辑
              </el-button>
              <el-button
                type="text"
                size="mini"
                @click.prevent="copy(scope.row)"
              >
                复制
              </el-button>
              <el-button
                type="text"
                size="mini"
                @click="handleTest(scope.row)"
              >
                连通测试
              </el-button>
              <el-button
                type="text"
                size="mini"
                @click="handleScan(scope.row)"
              >
                扫描数据源
              </el-button>
              <el-button
                type="text"
                size="mini"
                style="color: #f56c6c"
                @click.prevent="deleteItem(scope.row.id)"
              >
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-row>

      <el-row class="mt-4 flex-row-reverse">
        <el-pagination
          :current-page="currentPage"
          :page-size="10"
          background
          layout="total, prev, pager, next, jumper"
          :total="total"
          @current-change="handleCurrentChange"
        />
      </el-row>
    </el-card>

    <AddEdit
      ref="addEditRef"
      :visible.sync="dialogVisible"
      :databaseList="databaseList"
      :initialData="editData"
      :isEdit="isEdit"
      :isDetail="isDetail"
      @success="handleSuccess"
    />

  </div>
</template>

<script>
import AddEdit from "./components/AddEdit.vue";
import { goScanPage } from "@/utils/dsRouteContext";
import {
  getDataSourceApi,
  dictDataList,
  getDataSourceDetailApi,
  deleteDataSourceApi,
  connectivityTest
} from "./api";

export default {
  name: "DataSource",
  components: { AddEdit },
  data() {
    return {
      databaseList: [],
      searchForm: {
        dsName: "",
        dbType: ""
      },
      tableData: [],
      loading: false,
      currentPage: 1,
      total: 0,
      multipleSelect: [],
      dialogVisible: false,
      editData: null,
      isEdit: false,
      isDetail: false
    };
  },
  created() {
    this.getDatabaseList();

    // 支持从路由 query 预填筛选条件
    const dbTypeFromQuery = this.$route && this.$route.query ? this.$route.query.dbType : "";
    if (dbTypeFromQuery) {
      this.searchForm.dbType = dbTypeFromQuery;
    }

    this.handleSearch();
  },
  methods: {
    getRowKey(row) {
      return row.id;
    },
    clearSelection() {
      this.multipleSelect = [];
      if (this.$refs.multipleTableRef) {
        this.$refs.multipleTableRef.clearSelection();
      }
    },
    async getDatabaseList() {
      try {
        const res = await dictDataList();
        if (res && res.code === 200) {
          this.databaseList = res.data || [];
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("获取数据库列表失败", e);
      }
    },

    search() {
      this.currentPage = 1;
      this.clearSelection();
      this.handleSearch();
    },

    async handleSearch() {
      try {
        this.loading = true;
        const res = await getDataSourceApi({
          ...this.searchForm,
          currentPage: this.currentPage,
          pageSize: 10
        });
        if (res && res.code === 200) {
          this.tableData = (res.data && res.data.records) || [];
          this.total = Number((res.data && (res.data.total || res.data.totalCount)) || 0);
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("查询失败，请稍后重试", e);
      } finally {
        this.loading = false;
      }
    },

    handleReset() {
      this.searchForm.dsName = "";
      this.searchForm.dbType = "";
      this.currentPage = 1;
      this.clearSelection();
      this.handleSearch();
    },

    handleSelectionChange(val) {
      this.multipleSelect = (val || []).map(item => item.id);
    },

    delateMulti() {
      this.$confirm("确定要删除吗？", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      })
        .then(() => {
          this.deleteMultiApi();
        })
        .catch(() => {
          this.$message.info("已取消删除");
        });
    },

    async deleteMultiApi() {
      try {
        const res = await deleteDataSourceApi({
          idList: this.multipleSelect.map(String)
        });
        if (res && res.code === 200) {
          this.$message.success("删除成功");
          this.clearSelection();
          this.currentPage = 1;
          this.handleSearch();
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("删除失败，请稍后重试", e);
      }
    },

    handleCurrentChange(val) {
      this.currentPage = val;
      this.handleSearch();
    },

    add() {
      this.isEdit = false;
      this.isDetail = false;
      this.editData = null;
      this.dialogVisible = true;
    },

    async edit(row) {
      this.isEdit = true;
      this.isDetail = false;
      const res = await getDataSourceDetailApi({ id: String(row.id) });
      if (res && res.code === 200) {
        this.editData = res.data;
        this.dialogVisible = true;
      }
    },

    async copy(row) {
      this.isEdit = false;
      this.isDetail = false;
      const res = await getDataSourceDetailApi({ id: String(row.id) });
      if (res && res.code === 200 && res.data) {
        const data = { ...res.data };
        delete data.id;
        delete data.createTime;
        delete data.updateTime;
        delete data.creator;
        delete data.modifier;
        data.dsName = "";
        this.editData = data;
        this.dialogVisible = true;
      }
    },

    async detail(row) {
      this.isEdit = false;
      this.isDetail = true;
      const res = await getDataSourceDetailApi({ id: String(row.id) });
      if (res && res.code === 200) {
        this.editData = res.data;
        this.dialogVisible = true;
      }
    },

    handleSuccess() {
      this.currentPage = 1;
      this.handleSearch();
    },

    deleteItem(id) {
      this.$confirm("确定要删除吗？", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      })
        .then(() => {
          this.deleteItemApi(id);
        })
        .catch(() => {
          this.$message.info("已取消删除");
        });
    },

    async deleteItemApi(id) {
      try {
        const res = await deleteDataSourceApi({ idList: [String(id)] });
        if (res && res.code === 200) {
          this.$message.success("删除成功");
          this.currentPage = 1;
          this.handleSearch();
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("删除失败，请稍后重试", e);
      }
    },

    handleScan(row) {
      goScanPage(this.$router, { dsId: row.id, dsName: row.dsName });
    },

    // 连通测试（按数据源 id）
    async handleTest(row) {
      try {
        const res = await connectivityTest({ id: row.id });
        if (res && res.code === 200) {
          this.$message.success((res.msg || res.message) || "测试连接成功");
        } else if (res && (res.msg || res.message)) {
          this.$message.error(res.msg || res.message);
        }
      } catch (e) {
        // eslint-disable-next-line no-console
        console.error("连通测试失败", e);
      }
    }
  }
};
</script>

<style scoped lang="scss">
.el-card {
  border: 0;
}
.data-source {
  height: 100%;
}
.el-form-item {
  margin-bottom: 0;
}
.red-tag {
  color: red;
}

.search-form {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
}

.form-item {
  display: flex;
  align-items: center;
  margin-right: 20px;
}

.label {
  white-space: nowrap;
  margin-right: 8px;
}
</style>
