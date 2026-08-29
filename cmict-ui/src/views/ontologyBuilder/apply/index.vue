<template>
  <div class="app-container ontology-apply">
    <el-card class="box-card" style="margin-bottom: 12px;">
      <el-form :model="queryParams" size="small" :inline="true">
        <el-form-item label="本体名称">
          <el-input
            v-model="queryParams.ontologyName"
            placeholder="请输入本体名称"
            clearable
            style="width: 200px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item label="数据源">
          <el-input
            v-model="queryParams.dsName"
            placeholder="请输入数据源名称"
            clearable
            style="width: 200px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
          <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="box-card">
      <el-table v-loading="loading" :data="filteredList">
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column label="本体名称" prop="ontologyName" min-width="180" show-overflow-tooltip />
        <el-table-column label="数据源" prop="dsName" min-width="160" show-overflow-tooltip>
          <template slot-scope="scope">
            {{ scope.row.dsName || scope.row.dsId || "-" }}
          </template>
        </el-table-column>
        <el-table-column label="数据库类型" prop="dbType" width="110" />
        <el-table-column label="版本" prop="ontologyVersion" width="80" />
        <el-table-column label="对象类" prop="objectCount" width="80" align="center" />
        <el-table-column label="关系类" prop="relationCount" width="80" align="center" />
        <el-table-column label="行动类" prop="actionCount" width="80" align="center" />
        <el-table-column label="业务域" prop="domainCount" width="80" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template>
            <el-tag size="mini" type="success">已发布</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" prop="publishTime" width="170" />
        <el-table-column label="操作" align="center" width="300" fixed="right">
          <template slot-scope="scope">
            <el-button size="mini" type="text" icon="el-icon-view" @click="goPreview(scope.row)">预览</el-button>
            <el-button size="mini" type="text" icon="el-icon-download" @click="openConnectorDialog(scope.row)">生成连接器</el-button>
            <el-button size="mini" type="text" icon="el-icon-unlock" @click="handleRotateCredential(scope.row)">更新凭证</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!loading && filteredList.length === 0" class="empty-hint">
        暂无已发布本体，请先在「本体预览」中发布
      </div>
    </el-card>

    <el-dialog
      title="生成连接器"
      :visible.sync="connectorVisible"
      width="560px"
      append-to-body
      @closed="onConnectorClosed"
    >
      <el-form ref="connectorForm" :model="connectorForm" :rules="connectorRules" label-width="120px" size="small">
        <el-form-item label="平台访问地址" prop="publicBaseUrl">
          <el-input
            v-model="connectorForm.publicBaseUrl"
            placeholder="例如 https://example.com/dev-api"
            clearable
          />
          <div class="form-tip">写入连接器，外部 Agent 将用此地址调用本平台。默认已填当前访问地址。生成连接器不会更换凭证。</div>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="connectorVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmDownloadConnector">下载</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listPublishedOntology, ontologyConnectorUrl, rotateOntologyCredential } from "../api";
import { goOntologyPage } from "@/utils/dsRouteContext";

export default {
  name: "OntologyApply",
  data() {
    return {
      loading: false,
      list: [],
      queryParams: {
        ontologyName: "",
        dsName: ""
      },
      connectorVisible: false,
      connectorRow: null,
      connectorForm: {
        publicBaseUrl: ""
      },
      connectorRules: {
        publicBaseUrl: [
          { required: true, message: "请输入平台访问地址", trigger: "blur" },
          {
            validator: (rule, value, callback) => {
              const url = (value || "").trim();
              if (!/^https?:\/\//i.test(url)) {
                callback(new Error("地址必须以 http:// 或 https:// 开头"));
                return;
              }
              callback();
            },
            trigger: "blur"
          }
        ]
      }
    };
  },
  computed: {
    filteredList() {
      const name = (this.queryParams.ontologyName || "").trim().toLowerCase();
      const ds = (this.queryParams.dsName || "").trim().toLowerCase();
      return this.list.filter(row => {
        const matchName = !name || (row.ontologyName || "").toLowerCase().includes(name);
        const matchDs = !ds || (row.dsName || "").toLowerCase().includes(ds) || (row.dsId || "").toLowerCase().includes(ds);
        return matchName && matchDs;
      });
    }
  },
  created() {
    this.getList();
  },
  methods: {
    currentPlatformUrl() {
      const origin = window.location.origin;
      const base = process.env.VUE_APP_BASE_API || "";
      if (/^https?:\/\//i.test(base)) {
        return String(base).replace(/\/$/, "");
      }
      const prefix = base ? (base.startsWith("/") ? base : "/" + base) : "";
      return (origin + prefix).replace(/\/$/, "");
    },
    async getList() {
      this.loading = true;
      try {
        const res = await listPublishedOntology();
        if (res && res.code === 200) {
          this.list = res.data || [];
        } else {
          this.list = [];
        }
      } catch (e) {
        this.list = [];
        console.error(e);
      } finally {
        this.loading = false;
      }
    },
    handleQuery() {},
    resetQuery() {
      this.queryParams.ontologyName = "";
      this.queryParams.dsName = "";
    },
    goPreview(row) {
      goOntologyPage(this.$router, "/ontologyBuilder/preview", {
        dsId: row.dsId,
        dsName: row.dsName
      });
    },
    openConnectorDialog(row) {
      this.connectorRow = row;
      this.connectorForm.publicBaseUrl = this.currentPlatformUrl();
      this.connectorVisible = true;
      this.$nextTick(() => {
        if (this.$refs.connectorForm) {
          this.$refs.connectorForm.clearValidate();
        }
      });
    },
    onConnectorClosed() {
      this.connectorRow = null;
    },
    confirmDownloadConnector() {
      this.$refs.connectorForm.validate(valid => {
        if (!valid || !this.connectorRow) {
          return;
        }
        const name = (this.connectorRow.ontologyName || "ontology").replace(/[\\/:*?"<>|]/g, "_");
        const url = this.connectorForm.publicBaseUrl.trim().replace(/\/$/, "");
        this.$download.zip(ontologyConnectorUrl(this.connectorRow.dsId, url), name + "-connector.zip");
        this.connectorVisible = false;
      });
    },
    handleRotateCredential(row) {
      if (!row || !row.dsId) {
        return;
      }
      this.$confirm("更新凭证后，已发放的连接器将立即失效，需要重新「生成连接器」才能继续使用。确定更新？", "更新凭证", {
        type: "warning"
      }).then(async () => {
        try {
          const res = await rotateOntologyCredential({ dsId: row.dsId });
          if (res && res.code === 200) {
            this.$message.success("凭证已更新，请重新生成连接器");
          }
        } catch (e) {
          this.$message.error((e && e.message) || "更新凭证失败");
        }
      }).catch(() => {});
    }
  }
};
</script>

<style scoped lang="scss">
.ontology-apply {
  .empty-hint {
    text-align: center;
    color: #909399;
    font-size: 13px;
    padding: 24px 0 8px;
  }
  .form-tip {
    margin-top: 6px;
    line-height: 1.4;
    font-size: 12px;
    color: #909399;
  }
}
</style>
