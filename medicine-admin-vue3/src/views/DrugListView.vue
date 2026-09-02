<template>
<section class="drug-page">
    <div class="page-title">
      <div>
        <h1>药品管理</h1>
        <p>维护 OTC 药品分类、SPU 主信息、SKU 规格库存、分类归属和商品图片。</p>
      </div>
      <div class="page-actions">
        <el-button :loading="loading" @click="loadAll">刷新数据</el-button>
        <el-button type="primary" @click="openSpuDialog()">新增药品</el-button>
      </div>
    </div>

    <el-alert
      class="integration-alert"
      title="当前为管理端联调版本：药品主信息与分类已支持事务保存，登录鉴权和订单业务将在后续接入。"
      type="info"
      show-icon
      :closable="false"
    />

    <el-row :gutter="16" class="summary-row">
      <el-col :span="6">
        <el-card shadow="never" class="summary-card">
          <span>有效分类</span>
          <strong>{{ activeCategoryCount }}</strong>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="summary-card">
          <span>药品 SPU</span>
          <strong>{{ spus.length }}</strong>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="summary-card">
          <span>规格 SKU</span>
          <strong>{{ skus.length }}</strong>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="summary-card warning-card">
          <span>库存预警</span>
          <strong>{{ warningSkuCount }}</strong>
        </el-card>
      </el-col>
    </el-row>

    <div class="drug-workspace" v-loading="loading">
      <el-card shadow="never" class="category-panel">
        <template #header>
          <div class="card-header">
            <div>
              <strong>药品分类</strong>
              <small>一个药品可属于多个分类</small>
            </div>
            <el-button type="primary" link @click="openCategoryDialog()">新增</el-button>
          </div>
        </template>

        <el-input
          v-model="categoryKeyword"
          clearable
          placeholder="搜索分类名称或编码"
          class="panel-search"
        />

        <div class="category-scroll-area">
          <transition-group name="category-tree" tag="div" class="category-list">
            <div
              key="all-drugs"
              class="category-item category-filter-item"
              :class="{ 'is-active': selectedCategoryId === null }"
              @click="selectCategory(null)"
            >
              <div class="category-main">
                <span class="tree-toggle-placeholder" />
                <div class="category-copy">
                  <div>
                    <span class="category-name">全部药品</span>
                    <el-tag type="primary" size="small">{{ spus.length }}</el-tag>
                  </div>
                  <small>不限制药品分类</small>
                </div>
              </div>
            </div>
            <div
              v-for="row in visibleCategoryRows"
              :key="row.category.id"
              class="category-item category-filter-item"
              :class="{ 'is-active': selectedCategoryId === row.category.id }"
              :style="{ paddingLeft: `${12 + row.depth * 18}px` }"
              @click="selectCategoryRow(row)"
            >
              <div class="category-main">
                <span
                  class="tree-toggle"
                  :class="{
                    'has-children': row.hasChildren,
                    'is-expanded': row.hasChildren && isCategoryExpanded(row.category.id)
                  }"
                  aria-hidden="true"
                >
                  {{ row.hasChildren ? '›' : '' }}
                </span>
                <div class="category-copy">
                  <div>
                    <span class="category-name">{{ row.category.name }}</span>
                    <el-tag :type="row.category.status === 1 ? 'success' : 'info'" size="small">
                      {{ row.category.status === 1 ? '启用' : '停用' }}
                    </el-tag>
                  </div>
                  <small>
                    {{ row.category.code }} · {{ categoryDrugCount(row.category.id) }} 个药品
                  </small>
                </div>
              </div>
              <div class="row-actions compact-actions">
                <el-button link @click.stop="openCategoryDialog(row.category)">编辑</el-button>
                <el-button link type="danger" @click.stop="deleteCategory(row.category)">删除</el-button>
              </div>
            </div>
          </transition-group>
          <el-empty v-if="!categories.length" :image-size="72" description="还没有药品分类">
            <el-button type="primary" @click="openCategoryDialog()">创建第一个分类</el-button>
          </el-empty>
          <el-empty
            v-else-if="!visibleCategoryRows.length"
            :image-size="64"
            description="没有匹配的分类"
          />
        </div>
      </el-card>

      <el-card v-loading="catalogLoading" shadow="never" class="spu-panel">
        <template #header>
          <div class="card-header spu-card-header">
            <div>
              <strong>药品目录</strong>
              <small v-if="selectedCategory">
                当前分类：{{ selectedCategory.name }}{{ selectedCategoryHasChildren ? '（含子分类）' : '' }}
                · {{ categorySpus.length }} 个药品
              </small>
              <small v-else>全部药品 · SPU 保存共享药品信息，规格与库存通过 SKU 管理</small>
            </div>
            <div class="table-filters">
              <el-input
                v-model="spuKeyword"
                clearable
                placeholder="名称 / 编码 / 品牌 / 关键词"
              />
              <el-select v-model="spuStatusFilter" placeholder="全部状态" clearable>
                <el-option label="草稿" value="DRAFT" />
                <el-option label="在售" value="ON_SALE" />
                <el-option label="下架" value="OFF_SALE" />
              </el-select>
            </div>
          </div>
        </template>

        <el-table :data="filteredSpus" row-key="id" height="100%" stripe>
          <el-table-column label="药品" min-width="310">
            <template #default="scope">
              <div class="drug-cell">
                <el-image
                  v-if="drugCoverUrl(scope.row.id)"
                  class="drug-cover"
                  :src="drugCoverUrl(scope.row.id)"
                  :preview-src-list="[drugCoverUrl(scope.row.id)]"
                  preview-teleported
                  fit="contain"
                  lazy
                >
                  <template #error><div class="drug-cover-placeholder">暂无图片</div></template>
                </el-image>
                <div v-else class="drug-cover-placeholder">暂无图片</div>
                <div class="drug-name-cell">
                  <strong>{{ scope.row.genericName }}</strong>
                  <span>{{ scope.row.tradeName || scope.row.brandName || '暂无商品名' }}</span>
                  <small>{{ scope.row.spuCode }}</small>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="OTC" width="92">
            <template #default="scope">
              <el-tag :type="scope.row.otcType === 'OTC_A' ? 'warning' : 'success'">
                {{ scope.row.otcType === 'OTC_A' ? '甲类' : '乙类' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="分类" min-width="170">
            <template #default="scope">
              <div v-if="spuCategories(scope.row.id).length" class="tag-list">
                <el-tag
                  v-for="category in spuCategories(scope.row.id).slice(0, 3)"
                  :key="category.id"
                  size="small"
                  type="info"
                >
                  {{ category.name }}
                </el-tag>
                <span v-if="spuCategories(scope.row.id).length > 3" class="more-text">
                  +{{ spuCategories(scope.row.id).length - 3 }}
                </span>
              </div>
              <span v-else class="muted-text">未分类</span>
            </template>
          </el-table-column>
          <el-table-column label="规格/库存" width="130">
            <template #default="scope">
              <div class="stock-cell">
                <strong>{{ spuSkus(scope.row.id).length }} 个规格</strong>
                <span>可售 {{ availableStock(scope.row.id) }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="94">
            <template #default="scope">
              <el-tag :type="spuStatusType(scope.row.status)">
                {{ spuStatusLabel(scope.row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="更新时间" width="162">
            <template #default="scope">{{ formatTime(scope.row.updateTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="190" fixed="right">
            <template #default="scope">
              <el-button link type="primary" @click="openManage(scope.row)">管理</el-button>
              <el-button link @click="openSpuDialog(scope.row)">编辑</el-button>
              <el-button link type="danger" @click="deleteSpu(scope.row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty :image-size="90" description="暂无药品数据">
              <el-button type="primary" @click="openSpuDialog()">新增 OTC 药品</el-button>
            </el-empty>
          </template>
        </el-table>
      </el-card>
    </div>

    <el-dialog
      v-model="categoryDialogVisible"
      :title="categoryForm.id ? '编辑分类' : '新增分类'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="categoryFormRef" :model="categoryForm" :rules="categoryRules" label-width="90px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="categoryForm.name" maxlength="50" placeholder="例如：感冒用药" />
        </el-form-item>
        <el-form-item label="分类编码" prop="code">
          <el-input v-model="categoryForm.code" maxlength="50" placeholder="例如：COLD_MEDICINE" />
        </el-form-item>
        <el-form-item label="父分类">
          <el-select v-model="categoryForm.parentId" class="full-width">
            <el-option label="根分类" :value="0" />
            <el-option
              v-for="category in parentCategoryOptions"
              :key="category.id"
              :label="category.name"
              :value="category.id"
            />
          </el-select>
          <div class="field-help">用于建立“感冒用药 → 儿童感冒药”这类二级分类；没有上级时选择根分类。</div>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="categoryForm.description" type="textarea" :rows="3" maxlength="255" />
        </el-form-item>
        <el-form-item label="显示排序">
          <div>
            <el-input-number v-model="categoryForm.sort" :min="0" :max="9999" />
            <div class="field-help">数值越小，在分类列表中越靠前。</div>
          </div>
        </el-form-item>
        <el-form-item label="分类状态">
          <div>
            <el-switch
              v-model="categoryForm.status"
              :active-value="1"
              :inactive-value="0"
              active-text="启用"
              inactive-text="停用"
            />
            <div class="field-help">停用后不在用户端展示，已有药品关联仍会保留。</div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveCategory">保存分类</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="spuDialogVisible"
      :title="spuForm.id ? '编辑药品 SPU' : '新增药品 SPU'"
      width="820px"
      destroy-on-close
      top="5vh"
      @closed="clearSpuImage"
    >
      <el-form ref="spuFormRef" :model="spuForm" :rules="spuRules" label-position="top">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="SPU 编码（唯一）" prop="spuCode">
              <el-input v-model="spuForm.spuCode" maxlength="50" placeholder="例如：DRUG-000001" />
              <div class="field-help">同一种药的不同包装规格共用此编码，不能与其他药品重复。</div>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="药品通用名" prop="genericName">
              <el-input v-model="spuForm.genericName" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="商品名">
              <el-input v-model="spuForm.tradeName" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="品牌名称">
              <el-input v-model="spuForm.brandName" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="批准文号" prop="approvalNumber">
              <el-input v-model="spuForm.approvalNumber" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="生产企业" prop="manufacturer">
              <el-input v-model="spuForm.manufacturer" maxlength="200" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="OTC 类型" prop="otcType">
              <el-select v-model="spuForm.otcType" class="full-width">
                <el-option label="OTC 甲类" value="OTC_A" />
                <el-option label="OTC 乙类" value="OTC_B" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="剂型" prop="dosageForm">
              <el-select v-model="spuForm.dosageForm" class="full-width" placeholder="请选择剂型">
                <el-option label="片剂" value="片剂" />
                <el-option label="胶囊" value="胶囊" />
                <el-option label="颗粒" value="颗粒" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <el-select v-model="spuForm.status" class="full-width">
                <el-option label="草稿" value="DRAFT" />
                <el-option label="在售" value="ON_SALE" />
                <el-option label="下架" value="OFF_SALE" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="药品分类" prop="categoryIds">
              <el-select
                v-model="spuForm.categoryIds"
                class="full-width"
                multiple
                filterable
                collapse-tags
                collapse-tags-tooltip
                placeholder="请至少选择一个分类"
              >
                <el-option
                  v-for="category in categoryOptions"
                  :key="category.id"
                  :label="categoryOptionLabel(category)"
                  :value="category.id"
                />
              </el-select>
              <div class="field-help">支持选择多个分类；后续也可在药品管理抽屉中调整分类归属。</div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="主要成分" required>
              <div class="dynamic-fields">
                <div
                  v-for="(ingredient, index) in spuForm.ingredientRows"
                  :key="`ingredient-${index}`"
                  class="dynamic-field-row ingredient-row"
                >
                  <el-form-item
                    :prop="`ingredientRows.${index}.name`"
                    :rules="[{ required: true, message: '请输入成分名称', trigger: 'blur' }]"
                  >
                    <el-input v-model="ingredient.name" placeholder="成分名称，如：对乙酰氨基酚" maxlength="100" />
                  </el-form-item>
                  <el-form-item>
                    <el-input v-model="ingredient.amount" placeholder="含量（选填），如：0.5g" maxlength="100" />
                  </el-form-item>
                  <el-button
                    circle
                    plain
                    type="danger"
                    :disabled="spuForm.ingredientRows.length === 1"
                    aria-label="删除该成分"
                    @click="removeIngredientRow(index)"
                  >−</el-button>
                </div>
                <el-button class="add-row-button ingredient-add-button" plain type="primary" @click="addIngredientRow">
                  ＋ 添加成分
                </el-button>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="适应症">
              <el-input v-model="spuForm.indications" type="textarea" :rows="3" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="禁忌">
              <el-input v-model="spuForm.contraindications" type="textarea" :rows="3" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="用法用量">
              <el-input v-model="spuForm.dosage" type="textarea" :rows="3" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="注意事项">
              <el-input v-model="spuForm.precautions" type="textarea" :rows="3" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="不良反应">
              <el-input v-model="spuForm.adverseReactions" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="药物相互作用">
              <el-input v-model="spuForm.interactions" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="特殊人群说明">
              <el-input v-model="spuForm.specialPopulations" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="储存条件">
              <el-input v-model="spuForm.storageCondition" maxlength="255" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="搜索关键词">
              <div class="dynamic-fields keyword-fields">
                <div
                  v-for="(keyword, index) in spuForm.keywordRows"
                  :key="`keyword-${index}`"
                  class="dynamic-field-row keyword-row"
                >
                  <el-input v-model="keyword.value" placeholder="输入一个便于检索的关键词，如：退烧" maxlength="50" />
                  <el-button
                    circle
                    plain
                    type="danger"
                    :disabled="spuForm.keywordRows.length === 1"
                    aria-label="删除该关键词"
                    @click="removeKeywordRow(index)"
                  >−</el-button>
                </div>
                <el-button class="add-row-button" plain type="primary" @click="addKeywordRow">＋ 添加关键词</el-button>
              </div>
            </el-form-item>
          </el-col>
          <el-col v-if="!spuForm.id" :span="24">
            <el-form-item label="药品主图（可选）">
              <div class="spu-image-field">
                <el-upload
                  class="spu-image-uploader"
                  drag
                  action="#"
                  accept="image/jpeg,image/png,image/webp"
                  :auto-upload="false"
                  :show-file-list="false"
                  :on-change="handleSpuImageChange"
                >
                  <img v-if="spuImagePreview" :src="spuImagePreview" alt="药品主图预览" />
                  <div v-else class="upload-placeholder">
                    <span>点击或拖入药品主图</span>
                    <small>支持 JPG、PNG、WebP，大小不超过 5 MB</small>
                  </div>
                </el-upload>
                <div v-if="spuImageFile" class="selected-image-info">
                  <span>{{ spuImageFile.name }}</span>
                  <el-button link type="danger" @click="clearSpuImage">移除</el-button>
                </div>
                <div class="field-help">创建药品后将自动上传并登记为 SPU 主图，其他图片可稍后继续添加。</div>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="spuDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveSpu">
          {{ spuForm.id ? '保存修改' : '创建并配置规格' }}
        </el-button>
      </template>
    </el-dialog>

    <el-drawer
      v-model="manageDrawerVisible"
      :title="selectedSpu ? `${selectedSpu.genericName} · 商品配置` : '商品配置'"
      size="68%"
      destroy-on-close
    >
      <template v-if="selectedSpu">
        <div class="drawer-summary">
          <div>
            <el-tag :type="selectedSpu.otcType === 'OTC_A' ? 'warning' : 'success'">
              {{ selectedSpu.otcType }}
            </el-tag>
            <strong>{{ selectedSpu.tradeName || selectedSpu.genericName }}</strong>
            <span>{{ selectedSpu.manufacturer }}</span>
          </div>
          <el-button @click="openSpuDialog(selectedSpu)">编辑主信息</el-button>
        </div>

        <el-tabs v-model="manageTab" class="manage-tabs">
          <el-tab-pane label="规格与库存" name="skus">
            <div class="tab-toolbar">
              <div>
                <strong>SKU 规格</strong>
                <span>大盒、小盒等包装分别维护价格和汇总库存</span>
              </div>
              <el-button type="primary" @click="openSkuDialog()">新增规格</el-button>
            </div>
            <el-table :data="selectedSkus" border>
              <el-table-column prop="skuCode" label="SKU 编码" min-width="150" />
              <el-table-column prop="specification" label="规格" min-width="150" />
              <el-table-column prop="packageUnit" label="单位" width="70" />
              <el-table-column label="售价" width="100">
                <template #default="scope">¥{{ money(scope.row.salePrice) }}</template>
              </el-table-column>
              <el-table-column label="库存" width="130">
                <template #default="scope">
                  {{ scope.row.stockQuantity }} / 锁定 {{ scope.row.lockedQuantity }}
                </template>
              </el-table-column>
              <el-table-column label="预警" width="80">
                <template #default="scope">
                  <el-tag :type="isWarningSku(scope.row) ? 'danger' : 'success'" size="small">
                    {{ scope.row.warningThreshold }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="82">
                <template #default="scope">
                  <el-tag :type="scope.row.status === 1 ? 'success' : 'info'" size="small">
                    {{ scope.row.status === 1 ? '上架' : '下架' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="130" fixed="right">
                <template #default="scope">
                  <el-button link @click="openSkuDialog(scope.row)">编辑</el-button>
                  <el-button link type="danger" @click="deleteSku(scope.row)">删除</el-button>
                </template>
              </el-table-column>
              <template #empty>
                <el-empty :image-size="70" description="还没有规格">
                  <el-button type="primary" @click="openSkuDialog()">新增第一个 SKU</el-button>
                </el-empty>
              </template>
            </el-table>
          </el-tab-pane>

          <el-tab-pane label="分类归属" name="categories">
            <div class="relation-editor">
              <div>
                <h3>选择药品分类</h3>
                <p>一个 SPU 可以同时出现在多个分类中，例如“感冒用药”和“止痛退热”。</p>
              </div>
              <el-select
                v-model="relationCategoryIds"
                multiple
                filterable
                class="relation-select"
                placeholder="选择一个或多个分类"
              >
                <el-option
                  v-for="category in categoryOptions"
                  :key="category.id"
                  :label="categoryOptionLabel(category)"
                  :value="category.id"
                />
              </el-select>
              <div class="field-help relation-help">
                下拉框展示全部父子分类；停用分类会保留现有归属，并以“停用”标记区分。
              </div>
              <el-button type="primary" :loading="saving" @click="saveRelations">保存分类归属</el-button>
            </div>
          </el-tab-pane>

          <el-tab-pane label="商品图片" name="images">
            <div class="tab-toolbar">
              <div>
                <strong>SPU / SKU 图片</strong>
                <span>图片二进制直接保存在 MySQL，列表接口只返回元数据</span>
              </div>
              <el-button type="primary" @click="openImageDialog()">新增图片</el-button>
            </div>
            <el-table :data="selectedImages" border>
              <el-table-column label="预览" width="112">
                <template #default="scope">
                  <el-image
                    v-if="scope.row.previewUrl"
                    class="image-preview"
                    :src="scope.row.previewUrl"
                    :preview-src-list="[scope.row.previewUrl]"
                    preview-teleported
                    fit="contain"
                  >
                    <template #error><div class="image-error">无预览</div></template>
                  </el-image>
                  <div v-else class="image-preview image-error">无预览</div>
                </template>
              </el-table-column>
              <el-table-column prop="originalName" label="文件名" min-width="190" show-overflow-tooltip />
              <el-table-column label="大小" width="90">
                <template #default="scope">{{ formatFileSize(scope.row.fileSize) }}</template>
              </el-table-column>
              <el-table-column label="归属规格" min-width="150">
                <template #default="scope">{{ imageSkuLabel(scope.row.skuId) }}</template>
              </el-table-column>
              <el-table-column label="类型" width="110">
                <template #default="scope"><el-tag size="small">{{ scope.row.imageType }}</el-tag></template>
              </el-table-column>
              <el-table-column prop="sort" label="排序" width="75" />
              <el-table-column label="操作" width="130" fixed="right">
                <template #default="scope">
                  <el-button link @click="openImageDialog(scope.row)">编辑</el-button>
                  <el-button link type="danger" @click="deleteImage(scope.row)">删除</el-button>
                </template>
              </el-table-column>
              <template #empty><el-empty :image-size="70" description="还没有商品图片" /></template>
            </el-table>
          </el-tab-pane>

          <el-tab-pane label="说明书摘要" name="instruction">
            <el-descriptions :column="1" border class="instruction-box">
              <el-descriptions-item label="主要成分">
                {{ ingredientSummary(selectedSpu.activeIngredients) }}
              </el-descriptions-item>
              <el-descriptions-item label="适应症">{{ selectedSpu.indications || '未填写' }}</el-descriptions-item>
              <el-descriptions-item label="禁忌">{{ selectedSpu.contraindications || '未填写' }}</el-descriptions-item>
              <el-descriptions-item label="用法用量">{{ selectedSpu.dosage || '未填写' }}</el-descriptions-item>
              <el-descriptions-item label="注意事项">{{ selectedSpu.precautions || '未填写' }}</el-descriptions-item>
              <el-descriptions-item label="特殊人群">{{ selectedSpu.specialPopulations || '未填写' }}</el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>
        </el-tabs>
      </template>
    </el-drawer>

    <el-dialog
      v-model="skuDialogVisible"
      :title="skuForm.id ? '编辑 SKU 规格' : '新增 SKU 规格'"
      width="650px"
      destroy-on-close
    >
      <el-form ref="skuFormRef" :model="skuForm" :rules="skuRules" label-width="105px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="SKU 编码" prop="skuCode">
              <el-input v-model="skuForm.skuCode" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="商品条码">
              <el-input v-model="skuForm.barcode" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="16">
            <el-form-item label="规格" prop="specification">
              <el-input v-model="skuForm.specification" maxlength="200" placeholder="例如：0.5g×10片" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="包装单位" prop="packageUnit">
              <el-input v-model="skuForm.packageUnit" maxlength="20" placeholder="盒" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="销售价" prop="salePrice">
              <el-input-number v-model="skuForm.salePrice" :min="0" :precision="2" :step="1" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="市场价">
              <el-input-number v-model="skuForm.marketPrice" :min="0" :precision="2" :step="1" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="总库存">
              <el-input-number v-model="skuForm.stockQuantity" :min="0" :max="999999" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="锁定库存">
              <el-input-number
                v-model="skuForm.lockedQuantity"
                :min="0"
                :max="skuForm.stockQuantity"
                class="full-width"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="预警阈值">
              <el-input-number v-model="skuForm.warningThreshold" :min="0" :max="999999" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="最小购买数">
              <el-input-number v-model="skuForm.minPurchaseQuantity" :min="1" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="最大购买数">
              <el-input-number
                v-model="skuForm.maxPurchaseQuantity"
                :min="skuForm.minPurchaseQuantity"
                class="full-width"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="上架状态">
              <el-switch v-model="skuForm.status" :active-value="1" :inactive-value="0" active-text="上架" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="skuDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveSku">保存规格</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="imageDialogVisible"
      :title="imageForm.id ? '编辑商品图片' : '新增商品图片'"
      width="600px"
      destroy-on-close
      @closed="clearImageFile"
    >
      <el-form ref="imageFormRef" :model="imageForm" :rules="imageRules" label-width="95px">
        <el-form-item label="图片文件" :required="!imageForm.id">
          <div class="spu-image-field">
            <el-upload
              class="spu-image-uploader compact-image-uploader"
              drag
              action="#"
              accept="image/jpeg,image/png,image/webp"
              :auto-upload="false"
              :show-file-list="false"
              :on-change="handleImageFileChange"
            >
              <img v-if="imageFilePreview" :src="imageFilePreview" alt="商品图片预览" />
              <div v-else class="upload-placeholder compact-upload-placeholder">
                <span>{{ imageForm.id ? '点击选择新文件可替换当前图片' : '点击或拖入商品图片' }}</span>
                <small>图片将以二进制保存到数据库，最大 5 MB</small>
              </div>
            </el-upload>
            <div v-if="imageBinaryFile" class="selected-image-info">
              <span>{{ imageBinaryFile.name }}</span>
              <el-button link type="danger" @click="clearImageFile">移除</el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="归属规格">
          <el-select v-model="imageForm.skuId" clearable class="full-width" placeholder="不选择表示 SPU 公共图片">
            <el-option label="SPU 公共图片" :value="null" />
            <el-option
              v-for="sku in selectedSkus"
              :key="sku.id"
              :label="`${sku.specification}（${sku.skuCode}）`"
              :value="sku.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="图片类型" prop="imageType">
          <el-select v-model="imageForm.imageType" class="full-width">
            <el-option label="主图" value="MAIN" />
            <el-option label="详情图" value="DETAIL" />
            <el-option label="包装图" value="PACKAGE" />
            <el-option label="说明书图" value="INSTRUCTION" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="imageForm.sort" :min="0" :max="9999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="imageDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveImage">保存图片</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script src="./drug-list/DrugListView.js"></script>

<style scoped lang="scss" src="./drug-list/DrugListView.scss"></style>
