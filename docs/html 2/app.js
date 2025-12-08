// Vue 3 + Element Plus 应用
const { createApp, ref, reactive, onMounted, onUnmounted, computed, nextTick } = Vue;
const { ElMessage, ElMessageBox } = ElementPlus;

// 禁用控制台调试输出，避免影响美观
try {
    console.log = () => {};
    console.warn = () => {};
    console.error = () => {};
} catch {}

const app = createApp({
    setup() {
        // 响应式数据
        const activeMenu = ref('dashboard');
        const currentUser = ref((localStorage.getItem('username') || '').trim());
        const currentSessionId = ref((() => { try { return localStorage.getItem('sessionId'); } catch { return null; } })());
        const currentScopeId = ref(''); // 当前业务范围ID，用于区分不同车型和业务类型的草稿
        const mainKeepLockOnClose = ref(false);
        const subKeepLockOnClose = ref(false);
        const categoryKeepLockOnClose = ref(false);
        const itemKeepLockOnClose = ref(false);
        const sysCategoryKeepLockOnClose = ref(false);
        const sysGroupKeepLockOnClose = ref(false);
        const partKeepLockOnClose = ref(false);
        
        // 追踪已编辑过的记录（持有锁且已提交过草稿）
        const editedCategories = ref(new Set());
        const editedItems = ref(new Set());
        const editedSysCategories = ref(new Set());
        const editedSysGroups = ref(new Set());
        const permanentlyLockedParts = new Set();
        const permanentlyLockedTemplates = new Set();  // 已进入草稿锁定状态的模板ID
        const permanentlyLockedTemplateNodes = new Set();
        
        // 统计数据
        const stats = reactive({
            totalCategories: 0,
            totalItems: 0,
            totalTemplates: 0,
            totalInstances: 0,
            totalUsages: 0
        });
        
        // 配置类别相关数据
        const categories = ref([]);
        const categoryLoading = ref(false);
        const categorySearch = reactive({
            keyword: ''
        });
        
        // 配置项相关数据
        const configItems = ref([]);
        const itemLoading = ref(false);
        const selectedCategoryId = ref(null);
        const itemSearch = reactive({
            keyword: ''
        });
        
        // 用法相关数据
        const usages = ref([]);
        const usageLoading = ref(false);
        const usageQuery = reactive({
            groupNodeId: '',
            statusFilter: 'ENABLED' // 默认只显示可用的用法
        });

        // 模板相关数据
        const templates = ref([]);
        const templateLoading = ref(false);
        const templateQuery = reactive({
            templateCode: '',
            nameKeyword: '',
            status: ''
        });

        // 实例相关数据
        const instances = ref([]);
        const instanceLoading = ref(false);
        const instanceQuery = reactive({
            instanceCode: '',
            nameKeyword: '',
            status: ''
        });

        // 可用的模板和实例列表（用于下拉选择）
        const availableTemplates = ref([]);
        const availableInstances = ref([]);

        // 用法对话框
        const usageDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            form: {
                usageId: null,
                usageName: '',
                instanceId: null,
                parentGroupNodeId: null,
                groupId: null,
                sortOrder: 1,
                explodedViewFile: null,
                creator: '管理员',
                combinations: [],
                bizId: null
            },
            rules: {
                usageName: [
                    { required: true, message: '请输入用法名称', trigger: 'blur' }
                ],
                instanceId: [
                    { required: true, message: '请输入实例ID', trigger: 'blur' }
                ],
                parentGroupNodeId: [
                    { required: true, message: '请输入父组节点ID', trigger: 'blur' }
                ],
                // groupId 不再作为必填
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });

        // 用法详情对话框
        const usageDetailDialog = reactive({
            visible: false,
            usageId: null,
            usageName: '',
            status: '',
            createdTime: '',
            updatedTime: '',
            combinations: [],
            explodedViewImg: '',
            explodedViewPreviewUrl: '',
            relatedParts: [],
            activeTab: 'basic'
        });
        
        // 关联备件加载状态
        const relatedPartsLoading = ref(false);
        
        // 配置组合加载状态
        const combinationsLoading = ref(false);

        // 图片查看对话框
        const imageDialog = reactive({
            visible: false,
            imageUrl: ''
        });
        // 计算配置项ID集合的签名（去重+排序后序列化），用于判重
        const makeConfigSignature = (ids) => {
            try {
                if (!Array.isArray(ids) || ids.length === 0) return '[]';
                const uniqSorted = Array.from(new Set(ids.map(v => Number(v)))).sort((a, b) => a - b);
                return uniqSorted.join(',');
            } catch {
                return '[]';
            }
        };
        const combinationCreateDialog = reactive({
            visible: false,
            loading: false,
            form: {
                combinationName: '',
                configItemIds: [],
                activeTab: '1',
                categoryConfigItems: {}
            }
        });

        // 配置组合-编辑对话框
        const combinationEditDialog = reactive({
            visible: false,
            loading: false,
            form: {
                combinationId: null,
                combinationName: '',
                configItemIds: [],
                activeTab: '1',
                categoryConfigItems: {}
            }
        });
        const systemGroups = ref([]);
        const allConfigItems = ref([]);

        // 模板对话框
        const templateDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            lockBizKey: null,  // 编辑锁业务键
            sessionId: null,   // 会话ID
            form: {
                templateId: null,
                templateCode: '',
                templateName: '',
                templateDesc: '',
                version: '',
                creator: '管理员',
                nodes: []
            },
            rules: {
                templateCode: [
                    { required: true, message: '请输入模板编码', trigger: 'blur' }
                ],
                templateName: [
                    { required: true, message: '请输入模板名称', trigger: 'blur' }
                ],
                version: [
                    { required: true, message: '请输入版本号', trigger: 'blur' }
                ],
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });

        // 模板节点对话框
        const templateNodeDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            parentNode: null,
            form: {
                tempId: null,
                nodeName: '',
                nodeNameEn: '',
                nodeType: 'CATEGORY',
                sortOrder: 1,
                nodeDesc: '',
                categoryId: null,
                groupId: null
            },
            rules: {
                nodeName: [
                    { required: false, message: '请输入节点名称', trigger: 'blur' }
                ],
                nodeType: [
                    { required: true, message: '请选择节点类型', trigger: 'change' }
                ],
                sortOrder: [
                    { required: true, message: '请输入排序序号', trigger: 'blur' }
                ]
            }
        });

        // 模板节点编辑对话框（用于草稿模式编辑已存在的节点）
        const templateNodeEditDialog = reactive({
            visible: false,
            loading: false,
            lockBizKey: null,
            sessionId: null,
            form: {
                nodeId: null,
                nodeName: '',
                nodeNameEn: '',
                sortOrder: 0
            },
            rules: {
                nodeName: [
                    { required: true, message: '请输入节点名称', trigger: 'blur' }
                ],
                sortOrder: [
                    { required: true, message: '请输入排序序号', trigger: 'blur' },
                    { type: 'number', min: 0, message: '排序序号必须大于等于0', trigger: 'blur' }
                ]
            }
        });

        // 版本管理对话框
        const versionManageDialog = reactive({
            visible: false,
            loading: false,
            templateCode: '',
            versions: []
        });

        // 模板详情对话框
        const templateDetailDialog = reactive({
            visible: false,
            data: null,
            templateName: '',
            templateId: null
        });

        // 当前选中的模板节点
        const selectedTemplateNode = ref(null);

        // 模板视图模式：'edit' 编辑模式 / 'preview' 预览模式
        const templateViewMode = ref('edit');

        // 实例对话框
        const instanceDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            form: {
                instanceId: null,
                templateId: null,
                instanceCode: '',
                instanceName: '',
                instanceDesc: '',
                seriesId: null,
                modelId: null,
                instanceVersion: '',
                creator: '管理员'
            },
            rules: {
                templateId: [
                    { required: true, message: '请选择模板', trigger: 'change' }
                ],
                instanceCode: [
                    { required: true, message: '请输入实例编码', trigger: 'blur' }
                ],
                instanceName: [
                    { required: true, message: '请输入实例名称', trigger: 'blur' }
                ],
                instanceVersion: [
                    { required: true, message: '请输入版本号', trigger: 'blur' }
                ],
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });

        // 实例详情对话框
        const instanceDetailDialog = reactive({
            visible: false,
            data: null,
            instanceName: ''
        });

        // 实例版本管理对话框
        const instanceVersionManageDialog = reactive({
            visible: false,
            loading: false,
            instanceCode: '',
            versions: []
        });

        // 实例对比对话框
        const instanceCompareDialog = reactive({
            visible: false,
            instance1Id: null,
            instance2Id: null,
            compareData: null,
            viewMode: 'side-by-side', // 'side-by-side' 或 'unified'
            showOnlyDifferences: false,
            ignoreWhitespace: false,
            diffStats: {
                added: 0,
                removed: 0,
                modified: 0
            }
        });

        // 右键菜单状态
        const contextMenu = reactive({
            visible: false,
            x: 0,
            y: 0,
            type: '', // 'template' 或 'instance'
            currentNode: null,
            currentData: null,
            currentTreeNode: null
        });

        // 节点添加对话框
        const nodeDialog = reactive({
            visible: false,
            loading: false,
            isEdit: false,
            type: '', // 'template' 或 'instance'
            parentData: null,
            categoryName: null, // 用于显示所属大类名称（模板管理时）
            categoryNameEn: null, // 用于显示所属大类英文名称
            form: {
                nodeName: '',
                nodeNameEn: '',
                nodeType: '',
                id: null, // 统一的ID字段，根据节点类型映射到categoryId/groupId/usageId
                sortOrder: 1
            },
            rules: {
                nodeType: [
                    { required: true, message: '请选择节点类型', trigger: 'change' }
                ],
                id: [
                    { required: true, message: '请选择条目', trigger: 'change' }
                ]
            }
        });
        
        // 对话框数据
        const categoryDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            lockBizKey: null,
            sessionId: null,
            form: {
                categoryCode: '',
                categoryName: '',
                sortOrder: 1,
                creator: '管理员'
            },
            rules: {
                categoryCode: [
                    { required: true, message: '请输入类别编码', trigger: 'blur' }
                ],
                categoryName: [
                    { required: true, message: '请输入类别名称', trigger: 'blur' }
                ],
                sortOrder: [
                    { required: true, message: '请输入排序序号', trigger: 'blur' }
                ],
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });
        
        const itemDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            lockBizKey: null,
            sessionId: null,
            form: {
                categoryId: null,
                itemCode: '',
                itemName: '',
                itemValue: '',
                creator: '管理员'
            },
            rules: {
                categoryId: [
                    { required: true, message: '请选择配置类别', trigger: 'change' }
                ],
                itemCode: [
                    { required: true, message: '请输入配置编码', trigger: 'blur' }
                ],
                itemName: [
                    { required: true, message: '请输入配置名称', trigger: 'blur' }
                ],
                itemValue: [
                    { required: true, message: '请输入配置值', trigger: 'blur' }
                ],
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });

        // 树形结构配置
        const templateTreeProps = {
            children: 'children',
            label: 'nodeName'
        };

        const instanceTreeProps = {
            children: 'children',
            label: 'nodeName'
        };

        // 已选择的大类/分组节点（用于在实例树中快捷操作）
        const selectedCategoryNode = ref(null);
        const selectedGroupNode = ref(null);

        // 实例详情窗口内展示：选中分组下的用法列表
        const selectedGroupUsages = ref([]);
        const selectedGroupUsagesLoading = ref(false);
        const selectedGroupUsagesDialogVisible = ref(false);

        const loadUsagesForGroup = async (groupNodeId) => {
            if (!groupNodeId) {
                selectedGroupUsages.value = [];
                return;
            }
            selectedGroupUsagesLoading.value = true;
            try {
                // 只使用后端 query_usages 获取基础信息
                const data = await request(`/api/v1/usage/query_usages?groupNodeId=${groupNodeId}`, { method: 'GET' });
                selectedGroupUsages.value = Array.isArray(data) ? data : [];
            } catch (e) {
                ElMessage.error('加载分组用法失败');
                selectedGroupUsages.value = [];
            } finally {
                selectedGroupUsagesLoading.value = false;
            }
        };

        // 节点类型工具方法
        const getNodeTypeText = (nodeType) => {
            const typeMap = {
                'CATEGORY': '系统大类',
                'GROUP': '系统分组',
                'USAGE': '用法'
            };
            return typeMap[nodeType] || nodeType;
        };

        const getNodeTypeColor = (nodeType) => {
            const colorMap = {
                'CATEGORY': 'primary',
                'GROUP': 'success',
                'USAGE': 'warning'
            };
            return colorMap[nodeType] || 'info';
        };

        // 格式化时间
        const formatDateTime = (dateTime) => {
            if (!dateTime) return '-';
            return new Date(dateTime).toLocaleString('zh-CN');
        };

        // 格式化状态（统一枚举）
        const formatStatus = (status) => {
            const statusMap = {
                'ENABLED': '启用',
                'DISABLED': '禁用',
                'DELETED': '删除',
                'DRAFT': '草稿',
                'CREATED': '已创建',
                'UPDATED': '已更新'
            };
            return statusMap[status] || status;
        };

        // 状态对应Tag类型（统一枚举）
        const statusTagType = (status) => {
            const typeMap = {
                'ENABLED': 'success',
                'DISABLED': 'danger',
                'DELETED': 'info',
                'DRAFT': 'warning',
                'CREATED': 'warning',
                'UPDATED': 'warning'
            };
            return typeMap[status] || 'info';
        };

        // 获取ID字段的占位符文本
        const getIdPlaceholder = (nodeType) => {
            const placeholderMap = {
                'CATEGORY': '请输入系统大类ID',
                'GROUP': '请输入系统分组ID',
                'USAGE': '请输入用法ID'
            };
            return placeholderMap[nodeType] || '请输入ID';
        };

        // 生成UUID（bizId）
        const generateUuidV4 = () => {
            try {
                if (window && window.crypto && typeof window.crypto.randomUUID === 'function') {
                    return window.crypto.randomUUID();
                }
            } catch {}
            const hex = [...Array(256).keys()].map(i => (i).toString(16).padStart(2, '0'));
            const r = crypto && crypto.getRandomValues ? crypto.getRandomValues(new Uint8Array(16)) : Array.from({ length: 16 }, () => Math.floor(Math.random() * 256));
            r[6] = (r[6] & 0x0f) | 0x40; // version 4
            r[8] = (r[8] & 0x3f) | 0x80; // variant
            return `${hex[r[0]]}${hex[r[1]]}${hex[r[2]]}${hex[r[3]]}-${hex[r[4]]}${hex[r[5]]}-${hex[r[6]]}${hex[r[7]]}-${hex[r[8]]}${hex[r[9]]}-${hex[r[10]]}${hex[r[11]]}${hex[r[12]]}${hex[r[13]]}${hex[r[14]]}${hex[r[15]]}`;
        };

        // 文件上传状态对应Tag类型
        const fileStatusTagType = (fileStatusCode) => {
            const map = {
                'UPLOADING': 'warning',
                'UPLOAD_SUCCESS': 'success',
                'UPLOAD_FAILED': 'danger'
            };
            return map[fileStatusCode] || 'info';
        };

        // API 基础配置
        const API_BASE = (window.API_BASE || 'http://localhost:8091');
        const apiBaseUrl = API_BASE;

        // 上传组件请求头（computed）
        const uploadHeaders = computed(() => {
            const headers = {};
            const userName = (currentUser.value || '').trim();
            if (userName) {
                headers['x-user-name'] = userName;
            }
            const sessionId = currentSessionId.value || localStorage.getItem('sessionId');
            if (sessionId) {
                headers['x-session-id'] = String(sessionId);
            }
            const scopeId = currentScopeId.value;
            if (scopeId) {
                headers['x-scope-id'] = String(scopeId);
            }
            return headers;
        });

        // HTTP 请求封装
        const request = async (url, options = {}) => {
            try {
                console.log('API Request:', `${API_BASE}${url}`, options);

                // 构建请求配置
                const fetchOptions = { ...options };

                // 默认 headers（携带当前用户）
                const userHeader = (currentUser.value || '').trim();
                if (!userHeader) {
                    window.location.href = 'login.html';
                    throw new Error('未登录，请先登录');
                }
                const baseHeaders = {
                    'x-user-name': userHeader
                };
                const sid = (currentSessionId.value || (() => { try { return localStorage.getItem('sessionId'); } catch { return null; } })());
                if (sid) {
                    baseHeaders['x-session-id'] = String(sid);
                }
                // 添加 scopeId 到 headers
                const scopeId = currentScopeId.value;
                if (scopeId) {
                    baseHeaders['x-scope-id'] = String(scopeId);
                }
                // 规范化外部headers，避免展开undefined导致TypeError
                const extraHeaders = (options && options.headers && typeof options.headers === 'object') ? options.headers : {};

                // 如果是FormData，不设置Content-Type，让浏览器自动设置
                if (!options.isFormData) {
                    fetchOptions.headers = {
                        'Content-Type': 'application/json',
                        ...baseHeaders,
                        ...extraHeaders
                    };
                } else {
                    fetchOptions.headers = {
                        ...baseHeaders,
                        ...extraHeaders
                    };
                    delete fetchOptions.isFormData; // 删除自定义标记
                }

                const response = await fetch(`${API_BASE}${url}`, fetchOptions);

                if (!response.ok) {
                    throw new Error(`HTTP error! status: ${response.status}`);
                }

                const data = await response.json();
                console.log('API Response:', data);

                // 检查响应码，支持字符串和数字类型
                const code = String(data.code);
                if (code !== '0000') {
                    console.error('API业务错误:', {
                        code: data.code,
                        info: data.info,
                        message: data.message
                    });
                    throw new Error(data.info || data.message || `请求失败，错误码: ${data.code}`);
                }

                console.log('API请求成功:', data.data);
                return data.data;
            } catch (error) {
                console.error('Request failed:', error);
                ElMessage.error(error.message || '网络请求失败');
                throw error;
            }
        };
        
        // 菜单切换
        const handleMenuSelect = (key) => {
            activeMenu.value = key;

            // 根据菜单加载对应数据
            switch (key) {
                case 'dashboard':
                    loadDashboardData();
                    break;
                case 'config-category':
                    console.log('切换到配置类别管理页面');
                    setScopeId(null, 'CONFIG_CATEGORY');
                    loadCategories();
                    break;
                case 'config-item':
                    console.log('切换到配置项管理页面');
                    setScopeId(null, 'CONFIG_ITEM');
                    loadCategories();
                    break;
                case 'template':
                    currentScopeId.value = 'TEMPLATE_STRUCTURE';
                    queryTemplates();
                    break;
                case 'instance':
                    currentScopeId.value = 'INSTANCE_STRUCTURE';
                    queryInstances();
                    break;
                case 'usage':
                    // 用法管理页面，无需额外加载数据
                    console.log('切换到用法管理页面');
                    // TODO: 用法的 scopeId 应该是 modelId + "_USAGE"，目前使用固定值
                    setScopeId(null, 'USAGE');
                    break;
                case 'part':
                    // 备件管理页面：改为进入页面时不强制刷新，由用户触发搜索或操作再加载
                    console.log('切换到备件管理页面');
                    // TODO: 备件的 scopeId 应该是 modelId + "_PART"，目前使用固定值
                    setScopeId(null, 'PART');
                    break;
                case 'workhour':
                    // 工时管理页面，加载工时列表
                    console.log('切换到工时管理页面');
                    // TODO: 工时的 scopeId 应该是 modelId + "_WORKHOUR"，目前使用固定值
                    setScopeId(null, 'WORKHOUR');
                    refreshWorkHours();
                    break;
                case 'workhour-format':
                    // 工时模板管理页面，加载工时模板列表
                    console.log('切换到工时模板管理页面');
                    // 工时模板是通用的，不涉及具体车型
                    setScopeId(null, 'WORK_HOUR_FORMAT');
                    refreshWorkHourFormats();
                    break;
                case 'system-category':
                    loadSysCategories();
                    break;
                case 'system-group':
                    loadSysCategories();
                    if (selectedSysCategoryId.value) loadSysGroupsByCategory(selectedSysCategoryId.value);
                    break;
                case 'series':
                    console.log('切换到车系管理页面');
                    setScopeId(null, 'CAR_SERIES');
                    loadCarSeries();
                    break;
                case 'model':
                    // 加载车系列表供选择，车型列表需要用户选择车系后才加载
                    console.log('切换到车型管理页面');
                    setScopeId(null, 'CAR_MODEL');
                    loadCarSeries();
                    break;
            }
        };
        
        // 加载仪表盘数据
        const loadDashboardData = async () => {
            try {
                // 并行加载各模块的统计数据
                const [categoriesData, templatesData, instancesData] = await Promise.allSettled([
                    // 加载配置类别数据
                    request('/api/v1/config/get_categories'),
                    // 加载结构模板数据
                    request('/api/v1/structure/template/query_templates', {
                        method: 'POST',
                        body: JSON.stringify({
                            templateCode: null,
                            status: null,
                            nameKeyword: null,
                            pageNo: 1,
                            pageSize: 1000
                        })
                    }),
                    // 加载结构实例数据
                    request('/api/v1/structure/instance/query_instances', {
                        method: 'POST',
                        body: JSON.stringify({
                            instanceCode: null,
                            nameKeyword: null,
                            status: null,
                            seriesId: null,
                            modelId: null,
                            pageNo: 1,
                            pageSize: 1000
                        })
                    })
                ]);

                console.log('API responses:', { categoriesData, templatesData, instancesData });

                // 统计配置类别数量
                if (categoriesData.status === 'fulfilled') {
                    const categories = categoriesData.value;
                    console.log('Categories data:', categories);
                    stats.totalCategories = Array.isArray(categories) ? categories.length : 0;

                    // 统计配置项数量（需要遍历每个类别）
                    let totalItems = 0;
                    if (Array.isArray(categories)) {
                        for (const category of categories) {
                            try {
                                const items = await request(`/api/v1/config/get_config_items?categoryId=${category.id}`);
                                console.log(`Items for category ${category.id}:`, items);
                                totalItems += Array.isArray(items) ? items.length : 0;
                            } catch (error) {
                                console.warn(`Failed to load items for category ${category.id}:`, error);
                            }
                        }
                    }
                    stats.totalItems = totalItems;
                } else {
                    console.error('Failed to load categories:', categoriesData.reason);
                    stats.totalCategories = 0;
                    stats.totalItems = 0;
                }

                // 统计结构模板数量
                if (templatesData.status === 'fulfilled') {
                    const templates = templatesData.value;
                    console.log('Templates data:', templates);
                    // 优先使用total字段，这是分页数据的总数
                    if (templates && typeof templates.total === 'number') {
                        stats.totalTemplates = templates.total;
                    } else if (Array.isArray(templates)) {
                        stats.totalTemplates = templates.length;
                    } else {
                        stats.totalTemplates = 0;
                    }
                } else {
                    console.error('Failed to load templates:', templatesData.reason);
                    stats.totalTemplates = 0;
                }

                // 统计结构实例数量
                if (instancesData.status === 'fulfilled') {
                    const instances = instancesData.value;
                    console.log('Instances data:', instances);
                    // 优先使用total字段，这是分页数据的总数
                    if (instances && typeof instances.total === 'number') {
                        stats.totalInstances = instances.total;
                    } else if (Array.isArray(instances)) {
                        stats.totalInstances = instances.length;
                    } else {
                        stats.totalInstances = 0;
                    }
                } else {
                    console.error('Failed to load instances:', instancesData.reason);
                    stats.totalInstances = 0;
                }

                // 用法数量暂时设为0，因为没有对应的查询接口
                stats.totalUsages = 0;

                console.log('Dashboard stats loaded:', stats);
            } catch (error) {
                console.error('Failed to load dashboard data:', error);
                // 设置默认值
                stats.totalCategories = 0;
                stats.totalItems = 0;
                stats.totalTemplates = 0;
                stats.totalInstances = 0;
                stats.totalUsages = 0;
            }
        };
        
        // 加载配置类别
        const loadCategories = async () => {
            categoryLoading.value = true;
            try {
                if (categorySearch.keyword && categorySearch.keyword.trim()) {
                    // 有搜索关键词时使用搜索接口
                    console.log('使用搜索接口查询类别:', categorySearch.keyword.trim());
                    const data = await request('/api/v1/config/search_categories', {
                        method: 'POST',
                        body: JSON.stringify({
                            categoryCode: null,
                            nameKeyword: categorySearch.keyword.trim()
                        })
                    });
                    categories.value = data || [];
                } else {
                    // 无搜索关键词时查询所有类别
                    console.log('查询所有配置类别');
                    const data = await request('/api/v1/config/get_categories');
                    categories.value = data || [];
                }
            } catch (error) {
                categories.value = [];
            } finally {
                categoryLoading.value = false;
            }
        };
        
        // 搜索配置类别
        const searchCategories = () => {
            console.log('搜索配置类别，关键词:', categorySearch.keyword);
            // 重新加载类别（会根据关键词自动选择接口）
            loadCategories();
        };

        // 清空搜索条件
        const clearSearch = () => {
            categorySearch.keyword = '';
            console.log('清空搜索条件，重新加载所有类别');
            loadCategories();
        };
        
        // 刷新配置类别
        const refreshCategories = () => {
            loadCategories();
        };
        
        // 显示创建类别对话框
        const showCreateCategoryDialog = () => {
            // 确保设置 scopeId
            setScopeId(null, 'CONFIG_CATEGORY');
            
            categoryDialog.visible = true;
            categoryDialog.isEdit = false;
            categoryDialog.lockBizKey = null;
            categoryDialog.sessionId = null;
            Object.assign(categoryDialog.form, {
                categoryCode: '',
                categoryName: '',
                sortOrder: 1,
                creator: '管理员'
            });
        };
        
        // 编辑配置类别
        const editCategory = async (row) => {
            try {
                // 确保设置 scopeId
                setScopeId(null, 'CONFIG_CATEGORY');
                
                // 如果已经持有锁（已编辑过），直接打开对话框
                if (editedCategories.value.has(row.id)) {
                    categoryDialog.visible = true;
                    categoryDialog.isEdit = true;
                    categoryDialog.lockBizKey = row.id;
                    // sessionId 保持原值
                    
                    // 重置表单验证状态
                    if (categoryFormRef.value) {
                        categoryFormRef.value.clearValidate();
                    }

                    // 填充表单数据
                    Object.assign(categoryDialog.form, {
                        id: row.id,
                        categoryCode: row.categoryCode,
                        categoryName: row.categoryName,
                        sortOrder: row.sortOrder
                    });

                    console.log('继续编辑配置类别（已持有锁）:', categoryDialog.form);
                    return;
                }
                
                // 否则需要获取编辑锁
                const res = await acquireEditLock(row.id, 30, 'CONFIG_CATEGORY');
                if (!res || !res.success) {
                    ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                    return;
                }

                categoryDialog.visible = true;
                categoryDialog.isEdit = true;
                categoryDialog.lockBizKey = row.id;
                categoryDialog.sessionId = res.sessionId;

                // 重置表单验证状态
                if (categoryFormRef.value) {
                    categoryFormRef.value.clearValidate();
                }

                // 填充表单数据
                Object.assign(categoryDialog.form, {
                    id: row.id,
                    categoryCode: row.categoryCode,
                    categoryName: row.categoryName,
                    sortOrder: row.sortOrder
                });

                console.log('编辑配置类别:', categoryDialog.form);
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };
        
        // 创建表单引用
        const categoryFormRef = ref(null);
        const itemFormRef = ref(null);
        const usageFormRef = ref(null);

        // 提交配置类别
        const submitCategory = async () => {
            // 表单验证
            if (!categoryFormRef.value) {
                console.error('表单引用未找到');
                return;
            }

            try {
                // 使用Element Plus的表单验证
                await categoryFormRef.value.validate();
            } catch (error) {
                console.log('表单验证失败:', error);
                return;
            }

            categoryDialog.loading = true;
            console.log('开始提交配置类别:', categoryDialog.form);

            try {
                if (categoryDialog.isEdit) {
                    await request(`/api/v1/config/update_category`, {
                        method: 'POST',
                        body: JSON.stringify({
                            categoryId: categoryDialog.form.id,
                            categoryCode: categoryDialog.form.categoryCode,
                            categoryName: categoryDialog.form.categoryName,
                            sortOrder: categoryDialog.form.sortOrder
                        })
                    });
                    ElMessage.success('已更新（草稿）');
                    
                    // 标记为已编辑（持有锁，后续不再释放）
                    if (categoryDialog.lockBizKey) {
                        editedCategories.value.add(categoryDialog.lockBizKey);
                    }
                } else {
                    await request('/api/v1/config/create_category', {
                        method: 'POST',
                        body: JSON.stringify({
                            categoryCode: categoryDialog.form.categoryCode,
                            categoryName: categoryDialog.form.categoryName,
                            sortOrder: categoryDialog.form.sortOrder,
                            creator: categoryDialog.form.creator
                        })
                    });
                    ElMessage.success('已创建（草稿）');
                }

                // 保存后关闭弹窗，但不释放锁（由 onClose 判断）
                categoryKeepLockOnClose.value = true;
                categoryDialog.visible = false;

                // 清空搜索关键词，确保显示所有数据
                categorySearch.keyword = '';

                // 刷新数据列表
                await loadCategories();
            } catch (error) {
                console.error('提交配置类别失败:', error);
                ElMessage.error('操作失败: ' + (error.message || '未知错误'));
            } finally {
                categoryDialog.loading = false;
            }
        };
        
        // 删除配置类别
        const deleteCategory = async (row) => {
            console.log('准备删除配置类别:', row);
            
            try {
                // 确保设置 scopeId
                setScopeId(null, 'CONFIG_CATEGORY');
                
                // 如果已经持有锁，可以直接删除；否则需要获取锁
                let needReleaseLock = false;
                if (!editedCategories.value.has(row.id)) {
                    const res = await acquireEditLock(row.id, 30, 'CONFIG_CATEGORY');
                    if (!res || !res.success) {
                        ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                        return;
                    }
                    needReleaseLock = true; // 标记需要释放锁
                }

                ElMessageBox.confirm(
                    `确定要删除配置类别"${row.categoryName}"吗？`,
                    '确认删除',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning',
                        dangerouslyUseHTMLString: false
                    }
                ).then(async () => {
                    try {
                        console.log('开始删除配置类别:', row.id);

                        await request(`/api/v1/config/delete_category?categoryId=${row.id}`, {
                            method: 'POST'
                        });

                        ElMessage.success('已删除（草稿）');

                        // 清空搜索条件并刷新数据
                        categorySearch.keyword = '';
                        await loadCategories();

                        // 删除成功后，从已编辑集合中移除并释放锁
                        editedCategories.value.delete(row.id);
                        await releaseEditLock(row.id, 'CONFIG_CATEGORY');

                    } catch (error) {
                        console.error('删除配置类别失败:', error);
                        ElMessage.error('删除失败: ' + (error.message || '未知错误'));
                        // 删除失败：如果是临时获取的锁则释放，已持有的锁保持
                        if (needReleaseLock) {
                            try { await releaseEditLock(row.id, 'CONFIG_CATEGORY'); } catch {}
                        }
                    }
                }).catch(() => {
                    console.log('用户取消删除');
                    // 用户取消删除：如果是临时获取的锁则释放，已持有的锁保持
                    if (needReleaseLock) {
                        releaseEditLock(row.id, 'CONFIG_CATEGORY');
                    }
                });
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };
        
        // 选择配置类别
        const selectCategory = async (categoryId) => {
            selectedCategoryId.value = categoryId;
            await loadConfigItems(categoryId);
        };
        
        // 加载配置项
        const loadConfigItems = async (categoryId) => {
            if (!categoryId) return;

            itemLoading.value = true;
            try {
                const data = await request(`/api/v1/config/get_config_items?categoryId=${categoryId}`);
                configItems.value = data || [];
            } catch (error) {
                configItems.value = [];
            } finally {
                itemLoading.value = false;
            }
        };
        
        // 显示创建配置项对话框
        const showCreateItemDialog = () => {
            // 确保设置 scopeId
            setScopeId(null, 'CONFIG_ITEM');
            
            itemDialog.visible = true;
            itemDialog.isEdit = false;
            itemDialog.lockBizKey = null;
            itemDialog.sessionId = null;
            Object.assign(itemDialog.form, {
                categoryId: selectedCategoryId.value,
                itemCode: '',
                itemName: '',
                itemValue: '',
                creator: '管理员'
            });
        };

        // 编辑配置项
        const editItem = async (row) => {
            try {
                // 确保设置 scopeId
                setScopeId(null, 'CONFIG_ITEM');
                
                // 如果已经持有锁（已编辑过），直接打开对话框
                if (editedItems.value.has(row.id)) {
                    itemDialog.visible = true;
                    itemDialog.isEdit = true;
                    itemDialog.lockBizKey = row.id;
                    // sessionId 保持原值
                    
                    // 重置表单验证状态
                    if (itemFormRef.value) {
                        itemFormRef.value.clearValidate();
                    }

                    // 填充表单数据
                    Object.assign(itemDialog.form, {
                        id: row.id,
                        categoryId: row.categoryId,
                        itemCode: row.itemCode,
                        itemName: row.itemName,
                        itemValue: row.itemValue
                    });

                    console.log('继续编辑配置项（已持有锁）:', itemDialog.form);
                    return;
                }
                
                // 否则需要获取编辑锁
                const res = await acquireEditLock(row.id, 30, 'CONFIG_ITEM');
                if (!res || !res.success) {
                    ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                    return;
                }

                itemDialog.visible = true;
                itemDialog.isEdit = true;
                itemDialog.lockBizKey = row.id;
                itemDialog.sessionId = res.sessionId;

                // 重置表单验证状态
                if (itemFormRef.value) {
                    itemFormRef.value.clearValidate();
                }

                // 填充表单数据
                Object.assign(itemDialog.form, {
                    id: row.id,
                    categoryId: row.categoryId,
                    itemCode: row.itemCode,
                    itemName: row.itemName,
                    itemValue: row.itemValue
                });

                console.log('编辑配置项:', itemDialog.form);
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };

        // 提交配置项
        const submitItem = async () => {
            // 表单验证
            if (!itemFormRef.value) {
                console.error('配置项表单引用未找到');
                return;
            }

            try {
                // 使用Element Plus的表单验证
                await itemFormRef.value.validate();
            } catch (error) {
                console.log('配置项表单验证失败:', error);
                return;
            }

            itemDialog.loading = true;
            console.log('开始提交配置项:', itemDialog.form);

            try {
                if (itemDialog.isEdit) {
                    await request('/api/v1/config/update_config_item', {
                        method: 'POST',
                        body: JSON.stringify({
                            itemId: itemDialog.form.id,
                            categoryId: itemDialog.form.categoryId,
                            itemCode: itemDialog.form.itemCode,
                            itemName: itemDialog.form.itemName,
                            itemValue: itemDialog.form.itemValue
                        })
                    });
                    ElMessage.success('已更新（草稿）');
                    
                    // 标记为已编辑（持有锁，后续不再释放）
                    if (itemDialog.lockBizKey) {
                        editedItems.value.add(itemDialog.lockBizKey);
                    }
                } else {
                    await request('/api/v1/config/create_config_item', {
                        method: 'POST',
                        body: JSON.stringify({
                            categoryId: itemDialog.form.categoryId,
                            itemCode: itemDialog.form.itemCode,
                            itemName: itemDialog.form.itemName,
                            itemValue: itemDialog.form.itemValue,
                            creator: itemDialog.form.creator
                        })
                    });
                    ElMessage.success('已创建（草稿）');
                }

                // 保存后关闭弹窗，但不释放锁（由 onClose 判断）
                itemKeepLockOnClose.value = true;
                itemDialog.visible = false;

                // 清空搜索关键词
                itemSearch.keyword = '';

                // 刷新配置项列表
                await loadConfigItems(selectedCategoryId.value);
            } catch (error) {
                console.error('提交配置项失败:', error);
                ElMessage.error('操作失败: ' + (error.message || '未知错误'));
            } finally {
                itemDialog.loading = false;
            }
        };

        // 删除配置项
        const deleteItem = async (row) => {
            console.log('准备删除配置项:', row);
            
            try {
                // 确保设置 scopeId
                setScopeId(null, 'CONFIG_ITEM');
                
                // 如果已经持有锁，可以直接删除；否则需要获取锁
                let needReleaseLock = false;
                if (!editedItems.value.has(row.id)) {
                    const res = await acquireEditLock(row.id, 30, 'CONFIG_ITEM');
                    if (!res || !res.success) {
                        ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                        return;
                    }
                    needReleaseLock = true; // 标记需要释放锁
                }

                ElMessageBox.confirm(
                    `确定要删除配置项"${row.itemName}"吗？`,
                    '确认删除',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning',
                        dangerouslyUseHTMLString: false
                    }
                ).then(async () => {
                    try {
                        console.log('开始删除配置项:', row.id);

                        await request(`/api/v1/config/delete_config_item?itemId=${row.id}`, {
                            method: 'POST'
                        });

                        ElMessage.success('已删除（草稿）');
                        console.log('删除成功，刷新配置项列表');

                        // 清空搜索条件并刷新配置项列表
                        itemSearch.keyword = '';
                        await loadConfigItems(selectedCategoryId.value);

                        // 删除成功后，从已编辑集合中移除并释放锁
                        editedItems.value.delete(row.id);
                        await releaseEditLock(row.id, 'CONFIG_ITEM');

                    } catch (error) {
                        console.error('删除配置项失败:', error);
                        ElMessage.error('删除失败: ' + (error.message || '未知错误'));
                        // 删除失败：如果是临时获取的锁则释放，已持有的锁保持
                        if (needReleaseLock) {
                            try { await releaseEditLock(row.id, 'CONFIG_ITEM'); } catch {}
                        }
                    }
                }).catch(() => {
                    console.log('用户取消删除');
                    // 用户取消删除：如果是临时获取的锁则释放，已持有的锁保持
                    if (needReleaseLock) {
                        releaseEditLock(row.id, 'CONFIG_ITEM');
                    }
                });
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };

        // 搜索配置项
        const searchItems = () => {
            console.log('搜索配置项，关键词:', itemSearch.keyword);
            if (itemSearch.keyword && itemSearch.keyword.trim()) {
                // 使用搜索接口
                loadConfigItemsByKeyword(itemSearch.keyword.trim());
            } else {
                // 重新加载当前类别的配置项
                loadConfigItems(selectedCategoryId.value);
            }
        };

        // 清空配置项搜索
        const clearItemSearch = () => {
            itemSearch.keyword = '';
            console.log('清空配置项搜索条件，重新加载当前类别配置项');
            loadConfigItems(selectedCategoryId.value);
        };

        // 根据关键词搜索配置项
        const loadConfigItemsByKeyword = async (keyword) => {
            itemLoading.value = true;
            try {
                const data = await request(`/api/v1/config/search_config_items?keyword=${encodeURIComponent(keyword)}`);
                configItems.value = data || [];
            } catch (error) {
                configItems.value = [];
            } finally {
                itemLoading.value = false;
            }
        };

        // 退出登录
        const logout = () => {
            ElMessageBox.confirm('确定要退出登录吗？', '确认退出', {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning',
            }).then(() => {
                try { localStorage.removeItem('username'); } catch {}
                try { localStorage.removeItem('sessionId'); } catch {}
                currentUser.value = '';
                currentSessionId.value = null;
                window.location.href = 'login.html';
            });
        };
        
        // 可选：切换当前用户名（便于联调）
        const setCurrentUsername = (name) => {
            if (!name || !(name = String(name).trim())) {
                // 跳转到登录页重新设置
                try { localStorage.removeItem('username'); } catch {}
                try { localStorage.removeItem('sessionId'); } catch {}
                currentUser.value = '';
                currentSessionId.value = null;
                window.location.href = 'login.html';
                return;
            }
            currentUser.value = name;
            try { localStorage.setItem('username', name); } catch {}
            // 切换用户后清除会话ID，避免继承上一用户的编辑会话
            currentSessionId.value = null;
            if (mainWorkHourDialog && typeof mainWorkHourDialog === 'object') {
                mainWorkHourDialog.sessionId = null;
            }
            if (subWorkHourDialog && typeof subWorkHourDialog === 'object') {
                subWorkHourDialog.sessionId = null;
            }
            if (categoryDialog && typeof categoryDialog === 'object') {
                categoryDialog.sessionId = null;
            }
            if (itemDialog && typeof itemDialog === 'object') {
                itemDialog.sessionId = null;
            }
        };

        const promptSwitchUser = async () => {
            // 改为跳转登录页进行切换
            try { localStorage.removeItem('username'); } catch {}
            try { localStorage.removeItem('sessionId'); } catch {}
            currentUser.value = '';
            currentSessionId.value = null;
            window.location.href = 'login.html';
        };
        
        // ==================== 用法管理方法 ====================

        // 查询用法列表
        const queryUsages = async () => {
            if (!usageQuery.groupNodeId) {
                ElMessage.warning('请输入组节点ID');
                return;
            }

            usageLoading.value = true;
            try {
                console.log('查询用法列表，组节点ID:', usageQuery.groupNodeId, '状态过滤:', usageQuery.statusFilter);

                // 根据状态过滤选择不同的API
                let apiUrl;
                if (usageQuery.statusFilter === 'ALL') {
                    // 查询所有状态的用法
                    apiUrl = `/api/v1/usage/query_all_usages?groupNodeId=${usageQuery.groupNodeId}`;
                } else {
                    // 查询启用状态的用法（默认）
                    apiUrl = `/api/v1/usage/query_usages?groupNodeId=${usageQuery.groupNodeId}`;
                }

                const data = await request(apiUrl, {
                    method: 'GET'
                });

                // 如果是前端过滤已删除状态
                if (usageQuery.statusFilter === 'DISABLED') {
                    usages.value = (data || []).filter(usage => usage.status === 'DISABLED');
                } else {
                    usages.value = data || [];
                }
            } catch (error) {
                console.error('查询用法列表失败:', error);
                ElMessage.error('查询失败: ' + (error.message || '未知错误'));
                usages.value = [];
            } finally {
                usageLoading.value = false;
            }
        };

        // 清空查询条件
        const clearUsageQuery = () => {
            usageQuery.groupNodeId = '';
            usageQuery.statusFilter = 'ENABLED'; // 重置为默认状态
            usages.value = [];
            console.log('清空用法查询条件');
        };

        // 显示创建用法对话框
        const showCreateUsageDialog = async () => {
            usageDialog.visible = true;
            usageDialog.isEdit = false;
            Object.assign(usageDialog.form, {
                usageId: null,
                usageName: '',
                instanceId: '',
                parentGroupNodeId: '',
                groupId: '',
                sortOrder: 1,
                explodedViewFile: null,
                creator: '管理员',
                combinations: []
            });

            // 确保配置类别列表已加载
            if (categories.value.length === 0) {
                await loadCategories();
            }

            console.log('显示创建用法对话框，可用类别数量:', categories.value.length);
        };

        // 编辑用法
        const editUsage = (row) => {
            usageDialog.visible = true;
            usageDialog.isEdit = true;
            Object.assign(usageDialog.form, {
                usageId: row.id,
                usageName: row.usageName,
                groupId: null, // UsageBaseVO中没有groupId，需要用户重新输入
                explodedViewFile: null
            });
            console.log('编辑用法:', usageDialog.form);
        };

        // 提交用法
        const submitUsage = async () => {
            // 数据验证
            if (!usageDialog.form.usageName) {
                ElMessage.error('请输入用法名称');
                return;
            }

            if (!usageDialog.isEdit) {
                if (!usageDialog.form.instanceId) {
                    ElMessage.error('请输入实例ID');
                    return;
                }
                if (!usageDialog.form.parentGroupNodeId) {
                    ElMessage.error('请输入父组节点ID');
                    return;
                }
                // groupId 不再强制
                if (!usageDialog.form.creator) {
                    ElMessage.error('请输入创建人');
                    return;
                }
            }

            // 验证配置组合 + 判重
            if (usageDialog.form.combinations && usageDialog.form.combinations.length > 0) {
                const seen = new Set();
                for (let i = 0; i < usageDialog.form.combinations.length; i++) {
                    const combination = usageDialog.form.combinations[i];
                    if (!combination.combinationName) {
                        ElMessage.error(`请输入第${i + 1}个配置组合的名称`);
                        return;
                    }
                    if (!combination.configItemIds || combination.configItemIds.length === 0) {
                        ElMessage.error(`第${i + 1}个配置组合必须选择至少一个配置项`);
                        return;
                    }
                    const sig = makeConfigSignature(combination.configItemIds);
                    if (seen.has(sig)) {
                        ElMessage.error(`存在重复的配置组合（第${i + 1}个与前面某一项配置相同）`);
                        return;
                    }
                    seen.add(sig);
                }
            }

            // 不再隐式补全/强制携带 groupId

            usageDialog.loading = true;
            console.log('开始提交用法:', usageDialog.form);

            try {
                // 创建FormData对象用于文件上传
                const formData = new FormData();


                formData.append('usageName', usageDialog.form.usageName);

                // 不再附带 groupId

                if (usageDialog.isEdit) {
                    formData.append('usageId', usageDialog.form.usageId);
                    if (usageDialog.form.explodedViewFile) {
                        formData.append('explodedViewFile', usageDialog.form.explodedViewFile);
                    }
                    if (usageDialog.form.bizId) {
                        formData.append('bizId', usageDialog.form.bizId);
                    }

                    // 添加配置组合数据 - 使用数组形式
                    if (usageDialog.form.combinations && usageDialog.form.combinations.length > 0) {
                        usageDialog.form.combinations.forEach((combination, index) => {
                            formData.append(`combinations[${index}].combinationName`, combination.combinationName);

                            // 添加配置项ID列表
                            if (combination.configItemIds && combination.configItemIds.length > 0) {
                                combination.configItemIds.forEach((itemId, itemIndex) => {
                                    formData.append(`combinations[${index}].configItemIds[${itemIndex}]`, itemId);
                                });
                            }
                        });
                    }

                    await request('/api/v1/usage/update_usage', {
                        method: 'POST',
                        body: formData,
                        isFormData: true
                    });
                    ElMessage.success('更新成功');
                    
                    // 如果实例详情对话框打开，刷新实例树以显示更新后的用法信息
                    if (instanceDetailDialog.visible && instanceDetailDialog.data?.id) {
                        console.log('刷新实例树以显示更新后的用法');
                        await refreshTreeData('instance');
                    }
                } else {
                    // 确保必填字段不为null
                    if (usageDialog.form.instanceId && usageDialog.form.instanceId !== 'null') {
                        formData.append('instanceId', usageDialog.form.instanceId);
                    }
                    if (usageDialog.form.parentGroupNodeId && usageDialog.form.parentGroupNodeId !== 'null') {
                        formData.append('parentGroupNodeId', usageDialog.form.parentGroupNodeId);
                    }
                    formData.append('sortOrder', usageDialog.form.sortOrder || 1);
                    formData.append('creator', usageDialog.form.creator);

                    if (usageDialog.form.explodedViewFile) {
                        formData.append('explodedViewFile', usageDialog.form.explodedViewFile);
                    }
                    if (usageDialog.form.bizId) {
                        formData.append('bizId', usageDialog.form.bizId);
                    }

                    // 添加配置组合数据 - 使用数组形式
                    if (usageDialog.form.combinations && usageDialog.form.combinations.length > 0) {
                        console.log('添加配置组合数据，数量:', usageDialog.form.combinations.length);
                        usageDialog.form.combinations.forEach((combination, index) => {
                            console.log(`配置组合[${index}]:`, combination.combinationName, '配置项数量:', combination.configItemIds?.length || 0);
                            formData.append(`combinations[${index}].combinationName`, combination.combinationName);

                            // 添加配置项ID列表
                            if (combination.configItemIds && combination.configItemIds.length > 0) {
                                combination.configItemIds.forEach((itemId, itemIndex) => {
                                    console.log(`  配置项[${itemIndex}]:`, itemId);
                                    formData.append(`combinations[${index}].configItemIds[${itemIndex}]`, itemId);
                                });
                            }
                        });
                    } else {
                        console.log('没有配置组合数据');
                    }

                    // 打印FormData的所有键值对（用于调试）
                    console.log('FormData内容:');
                    for (let [key, value] of formData.entries()) {
                        console.log(`  ${key}:`, value);
                    }

                    console.log('准备发送创建用法请求...');
                    const result = await request('/api/v1/usage/create_usage', {
                        method: 'POST',
                        body: formData,
                        isFormData: true
                    });
                    console.log('创建用法请求成功，返回结果:', result);
                    ElMessage.success('创建成功');
                    
                    // 如果是从实例详情中创建的用法，刷新实例树以显示新创建的用法节点
                    if (usageDialog.fromGroup && instanceDetailDialog.visible && instanceDetailDialog.data?.id) {
                        console.log('刷新实例树以显示新创建的用法');
                        await refreshTreeData('instance');
                        ElMessage.success('用法已添加到实例树中');
                    }
                }

                // 关闭对话框
                usageDialog.visible = false;

                // 刷新列表
                if (usageQuery.groupNodeId) {
                    await queryUsages();
                }

                console.log('用法操作完成');
            } catch (error) {
                console.error('提交用法失败:', error);
                ElMessage.error('操作失败: ' + (error.message || '未知错误'));
            } finally {
                usageDialog.loading = false;
            }
        };

        // 查看用法详情：点击时调用 get_usage_detail 获取基础信息与组合（含爆炸图路径）
        // 防止重复请求用法详情
        let viewUsageDetailLoading = false;
        const viewUsageDetail = async (row) => {
            try {
                if (viewUsageDetailLoading) return;
                viewUsageDetailLoading = true;
                console.log('查看用法详情:', row.id, row.usageName);
                const data = await request(`/api/v1/usage/get_usage_detail?usageId=${row.id}`);
                // data.usage 为 UsageBaseVO
                const usageBase = data?.usage || {};

                usageDetailDialog.usageId = usageBase.id || row.id;
                usageDetailDialog.usageName = usageBase.usageName || row.usageName;
                usageDetailDialog.status = usageBase.status || row.status;
                usageDetailDialog.createdTime = usageBase.createdTime || row.createdTime;
                usageDetailDialog.updatedTime = usageBase.updatedTime || row.updatedTime;
                usageDetailDialog.explodedViewImg = usageBase.explodedViewImg || row.explodedViewImg;
                usageDetailDialog.explodedViewPreviewUrl = '';
                usageDetailDialog.combinations = data?.combinations || [];
                usageDetailDialog.relatedParts = [];
                usageDetailDialog.activeTab = 'basic';
                usageDetailDialog.visible = true;
            } catch (error) {
                console.error('获取用法详情失败:', error);
                ElMessage.error('获取详情失败: ' + (error.message || '未知错误'));
            } finally {
                viewUsageDetailLoading = false;
            }
        };

        // 详情页：显示新增配置组合对话框
        const showCreateCombinationDialog = async () => {
            try {
                if (!usageDetailDialog.usageId) {
                    ElMessage.warning('请先选择用法');
                    return;
                }
                // 确保类别已加载
                if (!Array.isArray(categories.value) || categories.value.length === 0) {
                    await loadCategories();
                }
                combinationCreateDialog.form = {
                    combinationName: '',
                    configItemIds: [],
                    activeTab: (categories.value[0]?.id || 1).toString(),
                    categoryConfigItems: {}
                };
                combinationCreateDialog.visible = true;
            } catch (e) {
                console.error('打开新增组合对话框失败:', e);
            }
        };

        // 详情页：提交新增配置组合
        const submitCreateCombination = async () => {
            // 简单校验
            const form = combinationCreateDialog.form;
            if (!form.combinationName) {
                ElMessage.error('请输入组合名称');
                return;
            }
            if (!form.configItemIds || form.configItemIds.length === 0) {
                ElMessage.error('请选择至少一个配置项');
                return;
            }
            // 补齐后端所需基础字段（仅 usageName）
            const baseUsageName = usageDetailDialog.usageName;
            if (!baseUsageName) {
                ElMessage.error('缺少用法名称，无法提交');
                return;
            }
            // 与当前用法已存在的组合判重（按配置项集合）
            try {
                const existingSigs = new Set(
                    (usageDetailDialog.combinations || []).map(c => {
                        const itemIds = Array.isArray(c.configItems) ? c.configItems.map(it => Number(it.id)) : [];
                        return makeConfigSignature(itemIds);
                    })
                );
                const newSig = makeConfigSignature(form.configItemIds);
                if (existingSigs.has(newSig)) {
                    ElMessage.error('该配置组合与已存在组合完全相同，请勿重复添加');
                    return;
                }
            } catch {}
            combinationCreateDialog.loading = true;
            try {
                const fd = new FormData();
                fd.append('usageId', usageDetailDialog.usageId);
                fd.append('usageName', baseUsageName);
                // 仅新增一个组合
                fd.append('combinations[0].combinationName', form.combinationName);
                form.configItemIds.forEach((itemId, idx) => {
                    fd.append(`combinations[0].configItemIds[${idx}]`, itemId);
                });

                await request('/api/v1/usage/update_usage', {
                    method: 'POST',
                    body: fd,
                    isFormData: true
                });
                ElMessage.success('新增配置组合成功');
                combinationCreateDialog.visible = false;
                await reloadUsageDetailIfOpen();
            } catch (e) {
                console.error('新增配置组合失败:', e);
                ElMessage.error('新增失败: ' + (e.message || '未知错误'));
            } finally {
                combinationCreateDialog.loading = false;
            }
        };

        // 详情页：显示编辑配置组合对话框
        const showEditCombinationDialog = async (combination) => {
            try {
                if (!usageDetailDialog.usageId) {
                    ElMessage.warning('请先选择用法');
                    return;
                }
                // 确保类别已加载
                if (!Array.isArray(categories.value) || categories.value.length === 0) {
                    await loadCategories();
                }
                const firstCategory = categories.value[0]?.id;
                const selectedIds = Array.isArray(combination.configItems)
                    ? combination.configItems.map(item => Number(item.id)).filter(Boolean)
                    : [];
                combinationEditDialog.form = {
                    combinationId: combination.id,
                    combinationName: combination.combinationName || '',
                    configItemIds: selectedIds,
                    activeTab: (firstCategory || 1).toString(),
                    categoryConfigItems: {}
                };
                combinationEditDialog.visible = true;
            } catch (e) {
                console.error('打开编辑组合对话框失败:', e);
            }
        };

        // 详情页：提交编辑配置组合
        const submitEditCombination = async () => {
            const form = combinationEditDialog.form;
            if (!form.combinationName) {
                ElMessage.error('请输入组合名称');
                return;
            }
            if (!form.configItemIds || form.configItemIds.length === 0) {
                ElMessage.error('请选择至少一个配置项');
                return;
            }
            // 补齐后端所需基础字段（仅 usageName）
            const baseUsageName = usageDetailDialog.usageName;
            if (!baseUsageName) {
                ElMessage.error('缺少用法名称，无法提交');
                return;
            }
            combinationEditDialog.loading = true;
            try {
                const fd = new FormData();
                fd.append('usageId', usageDetailDialog.usageId);
                fd.append('usageName', baseUsageName);
                // 携带组合ID以原地更新
                if (form.combinationId != null) {
                    fd.append('combinations[0].combinationId', form.combinationId);
                }
                fd.append('combinations[0].combinationName', form.combinationName);
                form.configItemIds.forEach((itemId, idx) => {
                    fd.append(`combinations[0].configItemIds[${idx}]`, itemId);
                });

                await request('/api/v1/usage/update_usage', {
                    method: 'POST',
                    body: fd,
                    isFormData: true
                });
                ElMessage.success('更新配置组合成功');
                combinationEditDialog.visible = false;
                await reloadUsageDetailIfOpen();
            } catch (e) {
                console.error('更新配置组合失败:', e);
                ElMessage.error('更新失败: ' + (e.message || '未知错误'));
            } finally {
                combinationEditDialog.loading = false;
            }
        };

        // 基本信息编辑：复用现有用法编辑框并预填
        const editCurrentUsage = () => {
            try {
                usageDialog.visible = true;
                usageDialog.isEdit = true;
                Object.assign(usageDialog.form, {
                    usageId: usageDetailDialog.usageId,
                    usageName: usageDetailDialog.usageName,
                    explodedViewFile: null
                });
                // 编辑仅允许修改名称，其余字段不在此对话框展示/修改
            } catch (e) {
                console.error('打开基本信息编辑失败:', e);
            }
        };

        // 详情标签点击：按需拉取配置组合、备件、爆炸图等
        const onUsageDetailTabClick = async (pane) => {
            const tab = pane?.paneName || pane?.props?.name || usageDetailDialog.activeTab;
            const usageId = usageDetailDialog.usageId;
            if (!usageId) return;

            if (tab === 'config') {
                // 组合已在打开详情时一并返回，避免重复请求
                return;
            } else if (tab === 'parts') {
                await loadRelatedParts(usageId);
            } else if (tab === 'exploded') {
                // 若有路径，通过下载接口获取 Blob 并生成预览地址
                const path = usageDetailDialog.explodedViewImg;
                if (!path) return;
                try {
                    const url = getFileDownloadUrl(path);
                    const res = await fetch(url, {
                        method: 'GET',
                        headers: {
                            'Accept': 'application/octet-stream',
                            'x-user-name': (() => { const u = (currentUser.value || '').trim(); if (!u) { window.location.href = 'login.html'; throw new Error('未登录，请先登录'); } return u; })(),
                            ...(() => { const sid = (currentSessionId.value || (() => { try { return localStorage.getItem('sessionId'); } catch { return null; } })()); return sid ? { 'x-session-id': String(sid) } : {}; })()
                        }
                    });
                    if (!res.ok) throw new Error(`下载失败: ${res.status}`);
                    const blob = await res.blob();
                    if (usageDetailDialog.explodedViewPreviewUrl) URL.revokeObjectURL(usageDetailDialog.explodedViewPreviewUrl);
                    usageDetailDialog.explodedViewPreviewUrl = URL.createObjectURL(blob);
                } catch (e) {
                    console.error('加载爆炸图预览失败:', e);
                    ElMessage.error('加载爆炸图失败: ' + (e.message || '未知错误'));
                }
            }
        };

        // 若详情窗开启，刷新当前用法详情（基础信息、组合与爆炸图路径）
        const reloadUsageDetailIfOpen = async () => {
            if (!usageDetailDialog.visible || !usageDetailDialog.usageId) return;
            try {
                const data = await request(`/api/v1/usage/get_usage_detail?usageId=${usageDetailDialog.usageId}`);
                const usageBase = data?.usage || {};
                usageDetailDialog.usageName = usageBase.usageName || usageDetailDialog.usageName;
                usageDetailDialog.status = usageBase.status || usageDetailDialog.status;
                usageDetailDialog.createdTime = usageBase.createdTime || usageDetailDialog.createdTime;
                usageDetailDialog.updatedTime = usageBase.updatedTime || new Date().toISOString();
                usageDetailDialog.explodedViewImg = usageBase.explodedViewImg || usageDetailDialog.explodedViewImg;
                usageDetailDialog.combinations = data?.combinations || usageDetailDialog.combinations;
                // 重置预览，避免显示陈旧图片
                if (usageDetailDialog.explodedViewPreviewUrl) {
                    URL.revokeObjectURL(usageDetailDialog.explodedViewPreviewUrl);
                    usageDetailDialog.explodedViewPreviewUrl = '';
                }
            } catch (e) {
                console.warn('刷新用法详情失败:', e);
            }
        };
        
        // 加载用法关联的备件
        const loadRelatedParts = async (usageId) => {
            if (!usageId) return;
            
            try {
                relatedPartsLoading.value = true;
                const response = await request(`/api/v1/usage_part/list?usageId=${usageId}`);
                usageDetailDialog.relatedParts = response || [];
                console.log('已加载关联备件:', usageDetailDialog.relatedParts);
            } catch (error) {
                console.error('加载关联备件失败:', error);
                ElMessage.error('加载关联备件失败: ' + error.message);
            } finally {
                relatedPartsLoading.value = false;
            }
        };
        
        // 搜索关联备件
        const searchRelatedParts = () => {
            if (!usageDetailDialog.relatedParts) return;
            
            const keyword = partSearch.keyword?.toLowerCase();
            if (!keyword) {
                // 如果没有关键词，重新加载所有备件
                loadRelatedParts(usageDetailDialog.usageId);
                return;
            }
            
            // 本地过滤
            const filteredParts = usageDetailDialog.relatedParts.filter(part => {
                return part.partCode?.toLowerCase().includes(keyword) || 
                       part.partName?.toLowerCase().includes(keyword);
            });
            
            usageDetailDialog.relatedParts = filteredParts;
        };
        
        // 解绑备件
        const unbindPart = async (part) => {
            try {
                await ElMessageBox.confirm(`确定要解绑备件 ${part.partCode} - ${part.partName} 吗?`, '确认解绑', {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    type: 'warning'
                });
                
                // 创建请求体
                const requestBody = {
                    usageId: usageDetailDialog.usageId,
                    partId: part.partId
                };
                
                // 发送POST请求
                await request('/api/v1/usage_part/unbind', {
                    method: 'POST',
                    body: JSON.stringify(requestBody)
                });
                
                ElMessage.success('解绑成功');
                
                // 重新加载关联备件
                loadRelatedParts(usageDetailDialog.usageId);
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('解绑备件失败:', error);
                    ElMessage.error('解绑备件失败: ' + error.message);
                }
            }
        };
        
        // 清空所有备件
        const clearAllParts = async () => {
            try {
                await ElMessageBox.confirm('确定要清空所有关联的备件吗?', '确认清空', {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    type: 'warning'
                });
                
                const params = {
                    usageId: usageDetailDialog.usageId
                };
                
                await request('/api/v1/usage_part/clear', {
                    method: 'POST',
                    body: JSON.stringify(params)
                });
                
                ElMessage.success('清空关联备件成功');
                
                // 重新加载关联备件
                loadRelatedParts(usageDetailDialog.usageId);
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('清空关联备件失败:', error);
                    ElMessage.error('清空关联备件失败: ' + error.message);
                }
            }
        };
        
        // 下载备件模板
        const downloadPartTemplate = async () => {
            try {
                // 使用原生fetch下载文件
                const response = await fetch(`${API_BASE}/api/v1/usage_part/download_template`, {
                    method: 'GET',
                    headers: {
                        'Accept': 'application/octet-stream',
                        'x-user-name': (() => { const u = (currentUser.value || '').trim(); if (!u) { window.location.href = 'login.html'; throw new Error('未登录，请先登录'); } return u; })(),
                        ...(() => { const sid = (currentSessionId.value || (() => { try { return localStorage.getItem('sessionId'); } catch { return null; } })()); return sid ? { 'x-session-id': String(sid) } : {}; })()
                    }
                });
                
                if (!response.ok) {
                    throw new Error(`下载失败: ${response.status}`);
                }
                
                // 获取文件blob
                const blob = await response.blob();
                
                // 创建下载链接
                const url = window.URL.createObjectURL(blob);
                const a = document.createElement('a');
                a.style.display = 'none';
                a.href = url;
                a.download = '用法备件关联模板.xlsx';
                document.body.appendChild(a);
                a.click();
                window.URL.revokeObjectURL(url);
                document.body.removeChild(a);
                
                ElMessage.success('模板下载成功');
            } catch (error) {
                console.error('下载模板失败:', error);
                ElMessage.error('下载模板失败: ' + error.message);
            }
        };
        
        // 上传文件前的验证
        const beforePartUpload = (file) => {
            // 验证文件类型
            const isExcel = file.type === 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' || 
                            file.type === 'application/vnd.ms-excel';
            if (!isExcel) {
                ElMessage.error('只能上传Excel文件!');
                return false;
            }
            
            // 验证文件大小 (5MB)
            const isLt5M = file.size / 1024 / 1024 < 5;
            if (!isLt5M) {
                ElMessage.error('文件大小不能超过5MB!');
                return false;
            }
            
            return true;
        };
        
        // 上传备件关联
        const uploadPartRelations = async (options) => {
            try {
                const { file } = options;
                
                // 创建FormData
                const formData = new FormData();
                formData.append('file', file);
                formData.append('usageId', usageDetailDialog.usageId);
                
                // 发送请求
                const response = await request('/api/v1/usage_part/batch_upload', {
                    method: 'POST',
                    body: formData,
                    isFormData: true
                });
                
                // 显示上传结果
                batchUploadResultDialog.results = response || [];
                batchUploadResultDialog.visible = true;
                
                // 计算成功和失败数量
                const successCount = response.filter(item => item.success).length;
                const failCount = response.length - successCount;
                
                if (failCount === 0) {
                    ElMessage.success(`成功导入 ${successCount} 条记录`);
                } else {
                    ElMessage.warning(`导入完成：成功 ${successCount} 条，失败 ${failCount} 条`);
                }
                
                // 重新加载关联备件
                loadRelatedParts(usageDetailDialog.usageId);
            } catch (error) {
                console.error('上传备件关联失败:', error);
                ElMessage.error('上传备件关联失败: ' + error.message);
            }
        };

        // 查看爆炸图
        const viewExplodedImage = async (row) => {
            try {
                const path = row.explodedViewImg || row.downloadUrl;
                if (!path) {
                    ElMessage.warning('该用法没有爆炸图');
                    return;
                }
                
                ElMessage.info('正在下载爆炸图...');
                
                const url = getFileDownloadUrl(path);
                const res = await fetch(url, {
                    method: 'GET',
                    headers: {
                        'Accept': 'application/octet-stream',
                        'x-user-name': (() => { const u = (currentUser.value || '').trim(); if (!u) { window.location.href = 'login.html'; throw new Error('未登录，请先登录'); } return u; })(),
                        ...(() => { const sid = (currentSessionId.value || (() => { try { return localStorage.getItem('sessionId'); } catch { return null; } })()); return sid ? { 'x-session-id': String(sid) } : {}; })()
                    }
                });
                
                if (!res.ok) throw new Error(`下载失败: ${res.status}`);
                
                const blob = await res.blob();
                const contentDisposition = res.headers.get('Content-Disposition');
                let filename = 'exploded-view.png';
                
                // 尝试从响应头获取文件名
                if (contentDisposition) {
                    const filenameMatch = contentDisposition.match(/filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/);
                    if (filenameMatch && filenameMatch[1]) {
                        filename = filenameMatch[1].replace(/['"]/g, '');
                    }
                } else {
                    // 从路径中提取文件名
                    const pathParts = path.split('/');
                    if (pathParts.length > 0) {
                        filename = pathParts[pathParts.length - 1];
                    }
                }
                
                const a = document.createElement('a');
                const objectUrl = window.URL.createObjectURL(blob);
                a.href = objectUrl;
                a.download = filename;
                a.style.display = 'none';
                document.body.appendChild(a);
                a.click();
                window.URL.revokeObjectURL(objectUrl);
                document.body.removeChild(a);
                
                ElMessage.success('下载成功');
                console.log('下载爆炸图:', path, '文件名:', filename);
            } catch (e) {
                console.error('下载爆炸图失败:', e);
                ElMessage.error(e.message || '下载失败');
            }
        };
        
        // 查看配置组合详情
        const viewCombinationDetails = (combination) => {
            try {
                console.log('查看配置组合详情:', combination);
                // 弹出对话框显示配置项明细
                ElMessageBox.alert(
                    `<div class="combination-details">
                        <h3>配置组合: ${combination.combinationName}</h3>
                        <div class="config-items">
                            ${combination.configItems && combination.configItems.length > 0 
                                ? combination.configItems.map(item => 
                                    `<div class="config-item">
                                        <span class="item-name">${item.itemName}:</span>
                                        <span class="item-value">${item.itemValue}</span>
                                    </div>`
                                ).join('')
                                : '<p>暂无配置项</p>'
                            }
                        </div>
                    </div>`,
                    '配置组合详情',
                    {
                        dangerouslyUseHTMLString: true,
                        confirmButtonText: '关闭'
                    }
                );
            } catch (error) {
                console.error('查看配置组合详情失败:', error);
                ElMessage.error('查看配置组合详情失败: ' + error.message);
            }
        };
        
        // 删除配置组合
        const deleteCombination = async (combination) => {
            try {
                await ElMessageBox.confirm(
                    `确定要删除配置组合"${combination.combinationName}"吗？此操作不可恢复。`,
                    '删除确认',
                    {
                        confirmButtonText: '确定删除',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );
                
                console.log('删除配置组合:', combination.id);
                // 发送请求删除配置组合
                await request(`/api/v1/usage/delete_combination?combinationId=${combination.id}`, {
                    method: 'POST'
                });
                
                // 从列表中移除该组合
                const index = usageDetailDialog.combinations.findIndex(item => item.id === combination.id);
                if (index !== -1) {
                    usageDetailDialog.combinations.splice(index, 1);
                }
                
                ElMessage.success('删除配置组合成功');
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('删除配置组合失败:', error);
                    ElMessage.error('删除配置组合失败: ' + error.message);
                }
            }
        };

        // 删除用法（逻辑删除）
        const deleteUsage = async (row) => {
            try {
                await ElMessageBox.confirm(
                    `确定要删除用法"${row.usageName}"吗？删除后可以在"仅已删除"状态中恢复。`,
                    '删除确认',
                    {
                        confirmButtonText: '确定删除',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                console.log('删除用法:', row.id);
                await request(`/api/v1/usage/delete_usage?usageId=${row.id}`, {
                    method: 'POST'
                });

                ElMessage.success('删除成功，可在"仅已删除"状态中恢复');
                
                // 重新查询列表
                await queryUsages();
                
                // 如果实例详情对话框打开，刷新实例树以移除被删除的用法节点
                if (instanceDetailDialog.visible && instanceDetailDialog.data?.id) {
                    console.log('刷新实例树以移除被删除的用法');
                    await refreshTreeData('instance');
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('删除用法失败:', error);
                    ElMessage.error('删除失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 恢复用法
        const restoreUsage = async (row) => {
            try {
                await ElMessageBox.confirm(
                    `确定要恢复用法"${row.usageName}"吗？恢复后用法将重新可用。`,
                    '恢复确认',
                    {
                        confirmButtonText: '确定恢复',
                        cancelButtonText: '取消',
                        type: 'success'
                    }
                );

                console.log('恢复用法:', row.id);
                await request(`/api/v1/usage/restore_usage?usageId=${row.id}`, {
                    method: 'POST'
                });

                ElMessage.success('恢复成功');
                // 重新查询列表
                await queryUsages();
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('恢复用法失败:', error);
                    ElMessage.error('恢复失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 处理文件选择
        const handleFileChange = (file) => {
            usageDialog.form.explodedViewFile = file.raw;
            // 为文件上传绑定业务ID（bizId），参考车型图标上传
            if (!usageDialog.form.bizId) {
                usageDialog.form.bizId = generateUuidV4();
            }
        };

        // 添加配置组合
        const addCombination = async () => {
            // 若配置类别未加载，则先加载一次（与配置页面一致的接口）
            if (!Array.isArray(categories.value) || categories.value.length === 0) {
                try {
                    const data = await request('/api/v1/config/get_categories');
                    categories.value = Array.isArray(data) ? data : [];
                } catch (e) {
                    ElMessage.error('加载配置类别失败');
                }
            }

            usageDialog.form.combinations.push({
                combinationName: '',
                configItemIds: [],
                activeTab: categories.value.length > 0 ? categories.value[0].id.toString() : '1',
                categoryConfigItems: {} // 存储各个类别的配置项 {categoryId: [items]}
            });
            // 预加载首个类别的配置项，提升可用性
            const combination = usageDialog.form.combinations[usageDialog.form.combinations.length - 1];
            const firstCategoryId = categories.value.length > 0 ? categories.value[0].id : null;
            if (firstCategoryId) {
                await loadConfigItemsForCategory(combination, firstCategoryId);
            }
        };

        // 移除配置组合
        const removeCombination = (index) => {
            usageDialog.form.combinations.splice(index, 1);
            console.log('移除配置组合，当前数量:', usageDialog.form.combinations.length);
        };

        // 为特定类别加载配置项
        const loadConfigItemsForCategory = async (combination, categoryId) => {
            try {
                console.log('加载配置类别下的配置项:', categoryId);
                const data = await request(`/api/v1/config/get_config_items?categoryId=${categoryId}`);

                // 存储到对应类别
                if (!combination.categoryConfigItems) {
                    combination.categoryConfigItems = {};
                }
                combination.categoryConfigItems[categoryId] = data || [];

                console.log(`加载类别${categoryId}的配置项成功，共`, data?.length || 0, '个');
            } catch (error) {
                console.error('加载配置项失败:', error);
                ElMessage.error('加载配置项失败');
            }
        };

        // 移除选中的配置项
        const removeConfigItem = (combination, itemId) => {
            const index = combination.configItemIds.indexOf(itemId);
            if (index > -1) {
                combination.configItemIds.splice(index, 1);
            }
            console.log('移除配置项:', itemId);
        };

        // 获取配置项名称（用于显示已选择的配置项）
        const getConfigItemName = (combination, itemId) => {
            // 遍历所有类别的配置项，找到对应的配置项
            for (const categoryId in combination.categoryConfigItems) {
                const items = combination.categoryConfigItems[categoryId];
                const item = items.find(item => item.id === itemId);
                if (item) {
                    return `${item.itemName} (${item.itemValue})`;
                }
            }
            return `配置项 ${itemId}`;
        };

        // ==================== 模板管理方法 ====================

        // 查询模板列表
        const queryTemplates = async () => {
            templateLoading.value = true;
            try {
                console.log('查询模板列表，查询条件:', templateQuery);
                const data = await request('/api/v1/structure/template/query_templates', {
                    method: 'POST',
                    body: JSON.stringify({
                        templateCode: templateQuery.templateCode || null,
                        status: templateQuery.status || null,
                        nameKeyword: templateQuery.nameKeyword || null,
                        pageNo: 1,
                        pageSize: 1000
                    })
                });

                console.log('模板API返回的原始数据:', data);
                console.log('数据类型:', typeof data);
                console.log('是否为数组:', Array.isArray(data));
                if (data && typeof data === 'object') {
                    console.log('数据的所有键:', Object.keys(data));
                }

                // 处理分页数据 - 根据实际API响应结构调整
                let templateList = [];
                if (data && Array.isArray(data.templates)) {
                    templateList = data.templates;
                    console.log('使用 data.templates，数量:', templateList.length);
                } else if (data && Array.isArray(data.records)) {
                    templateList = data.records;
                    console.log('使用 data.records，数量:', templateList.length);
                } else if (data && Array.isArray(data.list)) {
                    templateList = data.list;
                    console.log('使用 data.list，数量:', templateList.length);
                } else if (data && Array.isArray(data.data)) {
                    templateList = data.data;
                    console.log('使用 data.data，数量:', templateList.length);
                } else if (Array.isArray(data)) {
                    templateList = data;
                    console.log('直接使用 data 数组，数量:', templateList.length);
                } else {
                    templateList = [];
                    console.log('无法解析数据结构，设置为空数组');
                }

                templates.value = templateList;
                console.log('最终设置的模板列表:', templates.value);
                console.log('查询模板列表成功，共', templates.value.length, '条记录');
            } catch (error) {
                console.error('查询模板列表失败:', error);
                templates.value = [];
            } finally {
                templateLoading.value = false;
            }
        };

        // 清空模板查询条件
        const clearTemplateQuery = () => {
            templateQuery.templateCode = '';
            templateQuery.nameKeyword = '';
            templateQuery.status = '';
            queryTemplates();
        };

        // 显示创建模板对话框
        const showCreateTemplateDialog = async () => {
            templateDialog.visible = true;
            templateDialog.isEdit = false;
            Object.assign(templateDialog.form, {
                templateId: null,
                templateCode: '',
                templateName: '',
                templateDesc: '',
                version: '',
                creator: '管理员',
                nodes: []
            });
        };

        // 编辑模板（自动创建新版本）
        const editTemplate = async (row) => {
            try {
                // 如果状态是DRAFT，直接编辑
                if (row.status === 'DRAFT') {
                // 如果已持有锁（已编辑过），直接打开对话框
                if (permanentlyLockedTemplates.has(row.id)) {
                    templateDialog.visible = true;
                    templateDialog.isEdit = true;
                    templateDialog.lockBizKey = null;
                    templateDialog.sessionId = null;
                    Object.assign(templateDialog.form, {
                        templateId: row.id,
                        templateCode: row.templateCode,
                        templateName: row.templateName,
                        templateDesc: row.templateDesc,
                        version: row.version
                    });
                    console.log(`模板[${row.id}]已持有草稿锁，直接打开编辑对话框`);
                    return;
                }

                // 否则需要获取编辑锁
                const res = await acquireEditLock(row.id, 30, 'TEMPLATE_STRUCTURE');
                if (!res || !res.success) {
                    ElMessageBox.alert(
                        `该模板正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`,
                        '占用中',
                        { type: 'info' }
                    );
                    return;
                }

                templateDialog.visible = true;
                templateDialog.isEdit = true;
                templateDialog.lockBizKey = row.id;
                templateDialog.sessionId = res.sessionId;
                Object.assign(templateDialog.form, {
                    templateId: row.id,
                    templateCode: row.templateCode,
                    templateName: row.templateName,
                    templateDesc: row.templateDesc,
                    version: row.version
                });
                console.log('获取模板编辑锁成功，打开编辑对话框');
                    return;
                }

                // 如果不是DRAFT状态，创建新版本
                ElMessageBox.confirm(
                    '编辑模板将创建新版本，原版本不受影响。是否继续？',
                    '创建新版本',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'info'
                    }
                ).then(async () => {
                    try {
                        ElMessage.info('正在创建新版本...');
                        const data = await request(`/api/v1/structure/template/create_version_from_template?templateId=${row.id}`, {
                            method: 'POST'
                        });
                        
                        if (data && data.id) {
                            ElMessage.success('新版本创建成功，正在打开编辑对话框...');
                            // 刷新列表
                            await queryTemplates();
                            // 找到新创建的版本并打开编辑对话框
                            const newVersion = templates.value.find(t => t.id === data.id);
                            if (newVersion) {
                                await editTemplate(newVersion);
                            } else {
                                // 如果找不到，直接使用返回的数据
                                await editTemplate(data);
                            }
                        } else {
                            ElMessage.error('创建新版本失败：返回数据格式错误');
                        }
                    } catch (error) {
                        console.error('创建新版本失败:', error);
                        ElMessage.error('创建新版本失败: ' + (error.message || '未知错误'));
                    }
                }).catch(() => {
                    // 用户取消
                });
            } catch (e) {
                console.error('编辑模板失败:', e);
                ElMessage.error(e?.message || '编辑模板失败');
            }
        };

        // 显示版本管理对话框
        const showVersionManageDialog = async (row) => {
            try {
                versionManageDialog.templateCode = row.templateCode;
                versionManageDialog.loading = true;
                versionManageDialog.visible = true;
                
                const data = await request(`/api/v1/structure/template/find_all_versions?templateCode=${encodeURIComponent(row.templateCode)}`);
                versionManageDialog.versions = Array.isArray(data) ? data : [];
                console.log('查询所有版本成功，数量:', versionManageDialog.versions.length);
            } catch (error) {
                console.error('查询所有版本失败:', error);
                ElMessage.error('查询所有版本失败: ' + (error.message || '未知错误'));
                versionManageDialog.versions = [];
            } finally {
                versionManageDialog.loading = false;
            }
        };

        // 启用版本
        const activateVersion = async (templateId) => {
            try {
                await ElMessageBox.confirm(
                    '确定要启用此版本吗？启用后，当前启用的版本将被禁用。',
                    '启用版本',
                    {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                ElMessage.info('正在启用版本...');
                await request(`/api/v1/structure/template/activate_version?templateId=${templateId}`, {
                    method: 'POST'
                });
                
                ElMessage.success('版本启用成功');
                // 刷新列表
                    await queryTemplates();
                // 如果版本管理对话框打开，刷新版本列表
                if (versionManageDialog.visible) {
                    const templateCode = versionManageDialog.templateCode;
                    const data = await request(`/api/v1/structure/template/find_all_versions?templateCode=${encodeURIComponent(templateCode)}`);
                    versionManageDialog.versions = Array.isArray(data) ? data : [];
                }
                // 如果模板详情对话框打开，刷新详情
                if (templateDetailDialog.visible && templateDetailDialog.templateId === templateId) {
                    await viewTemplateDetail({ id: templateId });
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('启用版本失败:', error);
                    ElMessage.error('启用版本失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 禁用版本
        const disableVersion = async (templateId) => {
            try {
                await ElMessageBox.confirm(
                    '确定要禁用此版本吗？',
                    '禁用版本',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                ElMessage.info('正在禁用版本...');
                await request(`/api/v1/structure/template/disable_version?templateId=${templateId}`, {
                    method: 'POST'
                });
                
                ElMessage.success('版本禁用成功');
                // 刷新列表
                await queryTemplates();
                // 如果版本管理对话框打开，刷新版本列表
                if (versionManageDialog.visible) {
                    const templateCode = versionManageDialog.templateCode;
                    const data = await request(`/api/v1/structure/template/find_all_versions?templateCode=${encodeURIComponent(templateCode)}`);
                    versionManageDialog.versions = Array.isArray(data) ? data : [];
                }
                // 如果模板详情对话框打开，刷新详情
                if (templateDetailDialog.visible && templateDetailDialog.templateId === templateId) {
                    await viewTemplateDetail({ id: templateId });
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('禁用版本失败:', error);
                    ElMessage.error('禁用版本失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 删除版本
        const deleteVersion = async (templateId) => {
            try {
                await ElMessageBox.confirm(
                    '确定要删除此版本吗？删除后无法恢复。',
                    '删除版本',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                ElMessage.info('正在删除版本...');
                await request(`/api/v1/structure/template/delete_version?templateId=${templateId}`, {
                    method: 'POST'
                });
                
                ElMessage.success('版本删除成功');
                // 刷新列表
                await queryTemplates();
                // 如果版本管理对话框打开，刷新版本列表
                if (versionManageDialog.visible) {
                    const templateCode = versionManageDialog.templateCode;
                    const data = await request(`/api/v1/structure/template/find_all_versions?templateCode=${encodeURIComponent(templateCode)}`);
                    versionManageDialog.versions = Array.isArray(data) ? data : [];
                }
                // 如果模板详情对话框打开且删除的是当前查看的版本，关闭对话框
                if (templateDetailDialog.visible && templateDetailDialog.templateId === templateId) {
                    templateDetailDialog.visible = false;
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('删除版本失败:', error);
                    ElMessage.error('删除版本失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 检查模板是否是启用版本（计算属性）
        const isActiveTemplateVersion = computed(() => {
            if (!templateDetailDialog.data) return false;
            return templateDetailDialog.data.status === 'ENABLED';
        });

        // 复制模板（创建新版本）- 保留原有功能，但提示使用编辑功能
        const copyTemplate = async (row) => {
            ElMessageBox.alert(
                '请使用"编辑"功能创建新版本。编辑时会自动创建新版本，原版本不受影响。',
                '提示',
                { type: 'info' }
            );
        };

        // 切换模板状态（带编辑锁）- 统一使用 editTemplateStatus API
        const toggleTemplateStatus = async (row) => {
            let needReleaseLock = false;
            try {
                const newStatus = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED';
                const action = newStatus === 'ENABLED' ? '启用' : '禁用';

                // 如果已经持有锁，可以直接操作；否则需要获取锁
                if (!permanentlyLockedTemplates.has(row.id)) {
                    const res = await acquireEditLock(row.id, 30, 'TEMPLATE_STRUCTURE');
                    if (!res || !res.success) {
                        ElMessageBox.alert(
                            `该模板正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`,
                            '占用中',
                            { type: 'info' }
                        );
                        return;
                    }
                    needReleaseLock = true; // 标记需要释放锁
                }

                await ElMessageBox.confirm(
                    `确定要${action}模板"${row.templateName}"吗？`,
                    `${action}确认`,
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                console.log(`${action}模板:`, row.id, '新状态:', newStatus);
                // 统一调用 edit_template_status API
                await request('/api/v1/structure/template/edit_template_status', {
                    method: 'POST',
                    body: JSON.stringify({
                        templateId: row.id,
                        status: newStatus
                    })
                });

                ElMessage.success(`${action}成功（草稿）`);

                // 操作成功后，将此模板记录到持久锁定集合
                permanentlyLockedTemplates.add(row.id);
                needReleaseLock = false; // 不再释放锁
                console.log(`模板[${row.id}]进入草稿锁定状态，后续不再释放锁`);

                await queryTemplates();
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('切换模板状态失败:', error);
                    ElMessage.error('操作失败: ' + (error.message || '未知错误'));
                }
                // 操作失败：如果是临时获取的锁则释放，已持有的锁保持
                if (error !== 'cancel' && needReleaseLock) {
                    await releaseEditLock(row.id, 'TEMPLATE_STRUCTURE');
                }
            } finally {
                // 如果用户取消或失败，且是临时锁，需要释放
                if (needReleaseLock) {
                    await releaseEditLock(row.id, 'TEMPLATE_STRUCTURE');
                }
            }
        };

        // 查看模板详情
        const viewTemplateDetail = async (row) => {
            try {
                console.log('查看模板详情:', row.id);
                const data = await request(`/api/v1/structure/template/get_template_detail?templateId=${row.id}`);

                templateDetailDialog.data = data;
                templateDetailDialog.templateName = row.templateName;
                templateDetailDialog.templateId = row.id;
                templateDetailDialog.visible = true;

                // 如果是启用版本，自动切换到预览模式
                if (data.status === 'ENABLED') {
                    templateViewMode.value = 'preview';
                } else {
                    templateViewMode.value = 'edit';
                }

                console.log('获取模板详情成功，数据结构:', data);
                console.log('节点树数据:', data.nodeTree);
                if (data.nodeTree && data.nodeTree.length > 0) {
                    console.log('第一个节点示例:', data.nodeTree[0]);
                }
            } catch (error) {
                console.error('获取模板详情失败:', error);
                ElMessage.error('获取详情失败: ' + (error.message || '未知错误'));
            }
        };

        // ==================== 模板节点草稿操作方法 ====================

        // 编辑模板节点（草稿模式）
        const editTemplateNodeDraft = async (node) => {
            try {
                currentScopeId.value = 'TEMPLATE_STRUCTURE';

                // 如果已持有锁（已编辑过），直接打开对话框
                if (permanentlyLockedTemplateNodes.has(node.id)) {
                    templateNodeEditDialog.visible = true;
                    templateNodeEditDialog.lockBizKey = null;
                    templateNodeEditDialog.sessionId = null;
                    Object.assign(templateNodeEditDialog.form, {
                        nodeId: node.id,
                        nodeName: node.nodeName,
                        nodeNameEn: node.nodeNameEn || '',
                        sortOrder: node.sortOrder || 0
                    });
                    console.log(`节点[${node.id}]已持有草稿锁，直接打开编辑对话框`);
                    return;
                }

                // 否则，获取编辑锁
                const res = await acquireEditLock(node.id, 30, 'TEMPLATE_STRUCTURE_NODE');
                if (!res || !res.success) {
                    ElMessageBox.alert(
                        `该节点正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`,
                        '占用中',
                        { type: 'info' }
                    );
                    return;
                }

                templateNodeEditDialog.visible = true;
                templateNodeEditDialog.lockBizKey = node.id;
                templateNodeEditDialog.sessionId = res.sessionId;
                Object.assign(templateNodeEditDialog.form, {
                    nodeId: node.id,
                    nodeName: node.nodeName,
                    nodeNameEn: node.nodeNameEn || '',
                    sortOrder: node.sortOrder || 0
                });

                console.log('获取节点编辑锁成功，打开编辑对话框');
            } catch (error) {
                console.error('编辑节点失败:', error);
                ElMessage.error('编辑失败: ' + (error.message || '未知错误'));
            }
        };

        // 提交节点编辑（草稿模式）
        const submitTemplateNodeEdit = async () => {
            templateNodeEditDialog.loading = true;
            try {
                await request('/api/v1/structure/template/update_node', {
                    method: 'POST',
                    body: JSON.stringify({
                        nodeId: templateNodeEditDialog.form.nodeId,
                        nodeName: templateNodeEditDialog.form.nodeName,
                        nodeNameEn: templateNodeEditDialog.form.nodeNameEn,
                        sortOrder: templateNodeEditDialog.form.sortOrder
                    })
                });

                ElMessage.success('更新节点成功（草稿）');

                // 操作成功后，标记为持久锁定
                const nodeId = templateNodeEditDialog.form.nodeId;
                permanentlyLockedTemplateNodes.add(nodeId);
                console.log(`节点[${nodeId}]进入草稿锁定状态，后续不再释放锁`);

                templateNodeEditDialog.visible = false;
                templateNodeEditDialog.lockBizKey = null;
                templateNodeEditDialog.sessionId = null;

                // 刷新模板详情
                await refreshTemplateDetail();
            } catch (error) {
                console.error('更新节点失败:', error);
                ElMessage.error('更新失败: ' + (error.message || '未知错误'));
            } finally {
                templateNodeEditDialog.loading = false;
            }
        };

        // 移动模板节点（调整排序）
        const moveTemplateNode = async (node) => {
            // 检查是否是启用版本
            if (isActiveTemplateVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                return;
            }

            let needReleaseLock = false;
            try {
                // 如果未持有锁，需要先获取锁
                if (!permanentlyLockedTemplateNodes.has(node.id)) {
                    const res = await acquireEditLock(node.id, 30, 'TEMPLATE_STRUCTURE_NODE');
                    if (!res || !res.success) {
                        ElMessageBox.alert(
                            `该节点正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`,
                            '占用中',
                            { type: 'info' }
                        );
                        return;
                    }
                    needReleaseLock = true;
                }

                const { value: newSortOrder } = await ElMessageBox.prompt(
                    `请输入新的排序值（当前：${node.sortOrder || 0}）`,
                    '移动节点',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        inputPattern: /^\d+$/,
                        inputErrorMessage: '请输入有效的数字'
                    }
                );

                currentScopeId.value = 'TEMPLATE_STRUCTURE';

                await request('/api/v1/structure/template/move_node', {
                    method: 'POST',
                    body: JSON.stringify({
                        nodeId: node.id,
                        sortOrder: parseInt(newSortOrder)
                    })
                });

                ElMessage.success('移动节点成功（草稿）');

                // 操作成功后，将此节点记录到持久锁定集合
                permanentlyLockedTemplateNodes.add(node.id);
                needReleaseLock = false; // 成功后不再释放锁
                console.log(`节点[${node.id}]进入草稿锁定状态，后续不再释放锁`);

                await refreshTemplateDetail();
            } catch (error) {
                if (error === 'cancel') {
                    console.log('用户取消了移动操作');
                } else {
                    console.error('移动节点失败:', error);
                    ElMessage.error('移动失败: ' + (error.message || '未知错误'));
                }
            } finally {
                // 如果需要释放锁（操作未成功提交），则释放
                if (needReleaseLock) {
                    await releaseEditLock(node.id, 'TEMPLATE_STRUCTURE_NODE');
                    console.log(`节点[${node.id}]编辑锁已释放（未提交）`);
                }
            }
        };

        // 删除模板节点（草稿模式，级联删除）
        const deleteTemplateNode = async (node) => {
            // 检查是否是启用版本
            if (isActiveTemplateVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                return;
            }

            console.log('deleteTemplateNode 开始执行, nodeId=', node.id, 'nodeName=', node.nodeName);
            let needReleaseLock = false;
            try {
                // 如果未持有锁，需要先获取锁
                if (!permanentlyLockedTemplateNodes.has(node.id)) {
                    console.log('节点未持有锁，开始获取锁...');
                    const res = await acquireEditLock(node.id, 30, 'TEMPLATE_STRUCTURE_NODE');
                    console.log('获取锁结果:', res);
                    if (!res || !res.success) {
                        console.log('锁获取失败，节点被占用');
                        ElMessageBox.alert(
                            `该节点正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`,
                            '占用中',
                            { type: 'info' }
                        );
                        return;
                    }
                    console.log('锁获取成功');
                    needReleaseLock = true;
                } else {
                    console.log('节点已持有永久锁，跳过锁获取');
                }

                console.log('显示删除确认对话框...');
                await ElMessageBox.confirm(
                    `确定要删除节点 "${node.nodeName}" 吗？此操作将级联删除所有子节点！`,
                    '删除确认',
                    {
                        confirmButtonText: '确定删除',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                console.log('用户已确认删除，准备发送请求...');
                currentScopeId.value = 'TEMPLATE_STRUCTURE';

                console.log('发送删除请求: /api/v1/structure/template/delete_node?nodeId=' + node.id);
                await request(`/api/v1/structure/template/delete_node?nodeId=${node.id}`, {
                    method: 'POST'
                });

                console.log('删除请求成功');
                ElMessage.success('删除节点成功（草稿）');

                // 操作成功后，将此节点记录到持久锁定集合
                permanentlyLockedTemplateNodes.add(node.id);
                needReleaseLock = false; // 成功后不再释放锁
                console.log(`节点[${node.id}]进入草稿锁定状态，后续不再释放锁`);

                await refreshTemplateDetail();
            } catch (error) {
                if (error === 'cancel') {
                    console.log('用户取消了删除操作');
                } else {
                    console.error('删除节点失败:', error);
                    ElMessage.error('删除失败: ' + (error.message || '未知错误'));
                }
            } finally {
                // 如果需要释放锁（操作未成功提交），则释放
                if (needReleaseLock) {
                    await releaseEditLock(node.id, 'TEMPLATE_STRUCTURE_NODE');
                    console.log(`节点[${node.id}]编辑锁已释放（未提交）`);
                }
            }
        };

        // 删除模板节点草稿
        const deleteTemplateNodeDraft = async (node) => {
            try {
                // 获取草稿ID，优先使用draftId，如果没有则使用id
                let draftId = node?.draftId ?? node?.id;
                if (draftId == null) {
                    ElMessage.warning('无法获取草稿ID，请刷新页面后重试');
                    return;
                }
                
                await ElMessageBox.confirm(
                    `确定要删除节点草稿 "${node.nodeName || node.nodeCode}" 吗？`,
                    '删除草稿确认',
                    {
                        confirmButtonText: '确定删除',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                const ok = await request(`/api/v1/lock/delete_draft?draftId=${encodeURIComponent(draftId)}`, { 
                    method: 'POST' 
                });
                
                if (ok) {
                    ElMessage.success('删除草稿成功');
                    // 重新加载模板详情
                    await refreshTemplateDetail();
                } else {
                    ElMessage.warning('草稿可能未删除');
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('删除节点草稿失败:', error);
                    ElMessage.error('删除草稿失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 切换节点状态（启用/禁用，草稿模式）
        const toggleTemplateNodeStatus = async (node) => {
            // 检查是否是启用版本
            if (isActiveTemplateVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                return;
            }

            const newStatus = node.status === 'ENABLED' ? 'DISABLED' : 'ENABLED';
            const action = newStatus === 'ENABLED' ? '启用' : '禁用';
            let needReleaseLock = false;

            try {
                // 如果未持有锁，需要先获取锁
                if (!permanentlyLockedTemplateNodes.has(node.id)) {
                    const res = await acquireEditLock(node.id, 30, 'TEMPLATE_STRUCTURE_NODE');
                    if (!res || !res.success) {
                        ElMessageBox.alert(
                            `该节点正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`,
                            '占用中',
                            { type: 'info' }
                        );
                        return;
                    }
                    needReleaseLock = true;
                }

                await ElMessageBox.confirm(
                    `确定要${action}节点 "${node.nodeName}" 吗？此操作将级联影响所有子节点！`,
                    `${action}确认`,
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                currentScopeId.value = 'TEMPLATE_STRUCTURE';

                const apiPath = newStatus === 'ENABLED' 
                    ? '/api/v1/structure/template/enable_node' 
                    : '/api/v1/structure/template/disable_node';

                await request(`${apiPath}?nodeId=${node.id}`, {
                    method: 'POST'
                });

                ElMessage.success(`${action}节点成功（草稿）`);

                // 操作成功后，将此节点记录到持久锁定集合
                permanentlyLockedTemplateNodes.add(node.id);
                needReleaseLock = false; // 成功后不再释放锁
                console.log(`节点[${node.id}]进入草稿锁定状态，后续不再释放锁`);

                await refreshTemplateDetail();
            } catch (error) {
                if (error === 'cancel') {
                    console.log(`用户取消了${action}操作`);
                } else {
                    console.error(`${action}节点失败:`, error);
                    ElMessage.error(`${action}失败: ` + (error.message || '未知错误'));
                }
            } finally {
                // 如果需要释放锁（操作未成功提交），则释放
                if (needReleaseLock) {
                    await releaseEditLock(node.id, 'TEMPLATE_STRUCTURE_NODE');
                    console.log(`节点[${node.id}]编辑锁已释放（未提交）`);
                }
            }
        };

        // 刷新模板详情
        const refreshTemplateDetail = async () => {
            if (templateDetailDialog.templateId) {
                try {
                    const data = await request(`/api/v1/structure/template/get_template_detail?templateId=${templateDetailDialog.templateId}`);
                    templateDetailDialog.data = data;
                    console.log('刷新模板详情成功');
                } catch (error) {
                    console.error('刷新模板详情失败:', error);
                }
            }
        };

        // 节点编辑对话框关闭时的处理
        // 模板对话框关闭时的处理
        const onTemplateDialogClosed = async () => {
            // 如果模板已提交过草稿（在 permanentlyLockedTemplates 中），不释放锁
            if (templateDialog.form.templateId && permanentlyLockedTemplates.has(templateDialog.form.templateId)) {
                console.log(`模板[${templateDialog.form.templateId}]已提交草稿，关闭对话框时不释放锁`);
                return;
            }

            // 如果有锁且 sessionId，释放锁
            if (templateDialog.lockBizKey && templateDialog.sessionId) {
                try {
                    await releaseEditLock(
                        templateDialog.lockBizKey,
                        'TEMPLATE_STRUCTURE'
                    );
                    console.log(`释放模板编辑锁成功: ${templateDialog.lockBizKey}`);
                } catch (error) {
                    console.error('释放模板编辑锁失败:', error);
                }
            }
        };

        const onTemplateNodeEditDialogClosed = async () => {
            // 如果节点已提交过草稿（在 permanentlyLockedTemplateNodes 中），不释放锁
            if (permanentlyLockedTemplateNodes.has(templateNodeEditDialog.form.nodeId)) {
                console.log(`节点[${templateNodeEditDialog.form.nodeId}]已提交草稿，关闭对话框时不释放锁`);
                return;
            }

            // 如果有锁且 sessionId，释放锁
            if (templateNodeEditDialog.lockBizKey && templateNodeEditDialog.sessionId) {
                try {
                    await releaseEditLock(
                        templateNodeEditDialog.lockBizKey,
                        'TEMPLATE_STRUCTURE_NODE'
                    );
                    console.log(`释放节点编辑锁成功: ${templateNodeEditDialog.lockBizKey}`);
                } catch (error) {
                    console.error('释放节点编辑锁失败:', error);
                }
            }
        };

        // 删除模板草稿
        const deleteTemplateDraft = async (row) => {
            try {
                // 获取草稿ID，优先使用draftId，如果没有则使用id
                let draftId = row?.draftId ?? row?.id;
                if (draftId == null) {
                    ElMessage.warning('无法获取草稿ID，请刷新页面后重试');
                    return;
                }
                
                await ElMessageBox.confirm(
                    `确定要删除模板草稿 "${row.templateName || row.templateCode}" 吗？`,
                    '删除草稿确认',
                    {
                        confirmButtonText: '确定删除',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                const ok = await request(`/api/v1/lock/delete_draft?draftId=${encodeURIComponent(draftId)}`, { 
                    method: 'POST' 
                });
                
                if (ok) {
                    ElMessage.success('删除草稿成功');
                    // 重新加载模板列表
                    await queryTemplates();
                } else {
                    ElMessage.warning('草稿可能未删除');
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('删除模板草稿失败:', error);
                    ElMessage.error('删除草稿失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 删除模板（带编辑锁）- 统一使用 editTemplateStatus API
        const deleteTemplate = async (row) => {
            let needReleaseLock = false;
            try {
                // 如果已经持有锁，可以直接操作；否则需要获取锁
                if (!permanentlyLockedTemplates.has(row.id)) {
                    const res = await acquireEditLock(row.id, 30, 'TEMPLATE_STRUCTURE');
                    if (!res || !res.success) {
                        ElMessageBox.alert(
                            `该模板正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`,
                            '占用中',
                            { type: 'info' }
                        );
                        return;
                    }
                    needReleaseLock = true; // 标记需要释放锁
                }

                await ElMessageBox.confirm(
                    `确定要删除模板 "${row.templateName}" 吗？此操作将生成删除草稿！`,
                    '删除确认',
                    {
                        confirmButtonText: '确定删除',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                console.log('删除模板:', row.id, '状态改为: DELETED');
                // 统一调用 edit_template_status API，将状态改为 DELETED
                await request('/api/v1/structure/template/edit_template_status', {
                    method: 'POST',
                    body: JSON.stringify({
                        templateId: row.id,
                        status: 'DELETED'
                    })
                });
                ElMessage.success('删除成功（草稿）');

                // 操作成功后，将此模板记录到持久锁定集合
                permanentlyLockedTemplates.add(row.id);
                needReleaseLock = false; // 不再释放锁
                console.log(`模板[${row.id}]进入草稿锁定状态，后续不再释放锁`);

                await queryTemplates();
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('删除模板失败:', error);
                    ElMessage.error('删除失败: ' + (error.message || '未知错误'));
                }
                // 操作失败：如果是临时获取的锁则释放，已持有的锁保持
                if (error !== 'cancel' && needReleaseLock) {
                    await releaseEditLock(row.id, 'TEMPLATE_STRUCTURE');
                }
            } finally {
                // 如果用户取消或失败，且是临时锁，需要释放
                if (needReleaseLock) {
                    await releaseEditLock(row.id, 'TEMPLATE_STRUCTURE');
                }
            }
        };

        // 提交模板
        const submitTemplate = async () => {
            templateDialog.loading = true;
            try {
                if (templateDialog.isEdit) {
                    // 更新模板（草稿）
                    await request('/api/v1/structure/template/update_template', {
                        method: 'POST',
                        body: JSON.stringify({
                            templateId: templateDialog.form.templateId,
                            templateName: templateDialog.form.templateName,
                            templateDesc: templateDialog.form.templateDesc
                        })
                    });
                    ElMessage.success('更新成功（草稿）');

                    // 操作成功后，标记为持久锁定
                    const templateId = templateDialog.form.templateId;
                    permanentlyLockedTemplates.add(templateId);
                    console.log(`模板[${templateId}]进入草稿锁定状态，后续不再释放锁`);
                } else {
                    // 递归清洗节点，匹配后端DTO字段；并强制仅保留 CATEGORY/GROUP
                    const cleanseNodes = (nodes) => {
                        if (!Array.isArray(nodes)) return [];
                        return nodes
                            .filter(n => n.nodeType === 'CATEGORY' || n.nodeType === 'GROUP')
                            .map(n => ({
                                nodeName: n.nodeName,
                                nodeNameEn: n.nodeNameEn || null,
                                nodeType: n.nodeType,
                                sortOrder: n.sortOrder,
                                categoryId: n.nodeType === 'CATEGORY' ? (n.categoryId || null) : null,
                                groupId: n.nodeType === 'GROUP' ? (n.groupId || null) : null,
                                children: cleanseNodes(n.children || [])
                            }));
                    };
                    const cleanedNodes = cleanseNodes(templateDialog.form.nodes || []);

                    await request('/api/v1/structure/template/create', {
                        method: 'POST',
                        body: JSON.stringify({
                            templateCode: templateDialog.form.templateCode,
                            templateName: templateDialog.form.templateName,
                            templateDesc: templateDialog.form.templateDesc,
                            version: templateDialog.form.version,
                            creator: templateDialog.form.creator,
                            nodes: cleanedNodes
                        })
                    });
                    ElMessage.success('创建成功（草稿）');
                }

                templateDialog.visible = false;
                templateDialog.lockBizKey = null;
                templateDialog.sessionId = null;
                await queryTemplates();
            } catch (error) {
                console.error('提交模板失败:', error);
                ElMessage.error('操作失败: ' + (error.message || '未知错误'));
            } finally {
                templateDialog.loading = false;
            }
        };

        // 添加模板节点
        const addTemplateNode = () => {
            templateNodeDialog.isEdit = false;
            templateNodeDialog.parentNode = null;
            // 重置为大类根节点表单
            templateNodeDialog.form = {
                tempId: null,
                nodeName: '',
                nodeNameEn: '',
                nodeType: 'CATEGORY',
                sortOrder: (templateDialog.form.nodes?.length || 0) + 1,
                nodeDesc: '',
                categoryId: null,
                groupId: null
            };
            // 清空上次残留的分组列表
            sysGroups.value = [];
            // 先加载大类，再显示弹窗
            loadSysCategories();
            templateNodeDialog.visible = true;
        };

        // 添加子节点
        const addChildTemplateNode = (parentNode) => {
            templateNodeDialog.isEdit = false;
            templateNodeDialog.parentNode = parentNode;
            // 重置为分组表单
            templateNodeDialog.form = {
                tempId: null,
                nodeName: '',
                nodeNameEn: '',
                nodeType: 'GROUP',
                sortOrder: (parentNode.children?.length || 0) + 1,
                nodeDesc: '',
                categoryId: parentNode.categoryId || parentNode.id || null,
                groupId: null
            };
            // 自动锁定所属大类，加载对应分组
            if (templateNodeDialog.form.categoryId) sysGroups.value = [];
            if (templateNodeDialog.form.categoryId) loadSysGroupsByCategory(templateNodeDialog.form.categoryId);
            loadSysCategories();
            templateNodeDialog.visible = true;
        };

        // 编辑模板节点
        const editTemplateNode = (node) => {
            templateNodeDialog.visible = true;
            templateNodeDialog.isEdit = true;
            templateNodeDialog.parentNode = null;
            // 重置为编辑表单，类型保持当前
            templateNodeDialog.form = {
                tempId: node.tempId,
                nodeName: node.nodeName,
                nodeNameEn: node.nodeNameEn || '',
                nodeType: node.nodeType,
                sortOrder: node.sortOrder,
                nodeDesc: node.nodeDesc || '',
                categoryId: node.categoryId || null,
                groupId: node.groupId || null
            };
            loadSysCategories();
            if (node.categoryId) { sysGroups.value = []; loadSysGroupsByCategory(node.categoryId); }
        };

        // 删除模板节点
        const deleteTemplateNodeFromForm = (node) => {
            ElMessageBox.confirm(
                `确定要删除节点"${node.nodeName}"吗？删除后其所有子节点也将被删除。`,
                '删除确认',
                {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    type: 'warning'
                }
            ).then(() => {
                // 递归删除节点
                const removeNodeFromTree = (nodes, targetId) => {
                    for (let i = 0; i < nodes.length; i++) {
                        if (nodes[i].tempId === targetId) {
                            nodes.splice(i, 1);
                            return true;
                        }
                        if (nodes[i].children && removeNodeFromTree(nodes[i].children, targetId)) {
                            return true;
                        }
                    }
                    return false;
                };

                removeNodeFromTree(templateDialog.form.nodes, node.tempId);
                ElMessage.success('删除成功');
            }).catch(() => {
                console.log('用户取消删除');
            });
        };

        // 提交模板节点
        const submitTemplateNode = () => {
            templateNodeDialog.loading = true;
            try {
                // 根据选择自动填充中英文名称
                if (templateNodeDialog.form.nodeType === 'CATEGORY') {
                    const cat = (sysCategories.value || []).find(c => c.id === templateNodeDialog.form.categoryId);
                    templateNodeDialog.form.nodeName = cat?.categoryName || '';
                    templateNodeDialog.form.nodeNameEn = cat?.categoryNameEn || '';
                } else if (templateNodeDialog.form.nodeType === 'GROUP') {
                    const grp = (sysGroups.value || []).find(g => g.id === templateNodeDialog.form.groupId);
                    templateNodeDialog.form.nodeName = grp?.groupName || '';
                    templateNodeDialog.form.nodeNameEn = grp?.groupNameEn || '';
                }

                const nodeData = {
                    tempId: templateNodeDialog.form.tempId || Date.now() + Math.random(),
                    nodeName: templateNodeDialog.form.nodeName,
                    nodeNameEn: templateNodeDialog.form.nodeNameEn || null,
                    nodeType: templateNodeDialog.form.nodeType,
                    sortOrder: templateNodeDialog.form.sortOrder,
                    nodeDesc: templateNodeDialog.form.nodeDesc || null,
                    categoryId: templateNodeDialog.form.nodeType === 'CATEGORY' ? (templateNodeDialog.form.categoryId || null) : null,
                    groupId: templateNodeDialog.form.nodeType === 'GROUP' ? (templateNodeDialog.form.groupId || null) : null,
                    children: []
                };

                if (templateNodeDialog.isEdit) {
                    const updateNodeInTree = (nodes, targetId, newData) => {
                        for (let node of nodes) {
                            if (node.tempId === targetId) {
                                Object.assign(node, newData);
                                return true;
                            }
                            if (node.children && updateNodeInTree(node.children, targetId, newData)) {
                                return true;
                            }
                        }
                        return false;
                    };

                    updateNodeInTree(templateDialog.form.nodes, templateNodeDialog.form.tempId, nodeData);
                } else {
                    if (templateNodeDialog.parentNode) {
                        if (!templateNodeDialog.parentNode.children) {
                            templateNodeDialog.parentNode.children = [];
                        }
                        templateNodeDialog.parentNode.children.push(nodeData);
                    } else {
                        templateDialog.form.nodes.push(nodeData);
                    }
                }

                templateNodeDialog.visible = false;
                ElMessage.success(templateNodeDialog.isEdit ? '更新成功' : '添加成功');
            } catch (error) {
                console.error('提交节点失败:', error);
                ElMessage.error('操作失败: ' + (error.message || '未知错误'));
            } finally {
                templateNodeDialog.loading = false;
            }
        };



        // 允许拖拽放置（限制：仅允许CATEGORY作为父级，GROUP不能作为父级）
        const allowTemplateDrop = (draggingNode, dropNode, type) => {
            const drag = draggingNode?.data;
            const drop = dropNode?.data;
            // GROUP 只能放到 CATEGORY 内部
            if (drag?.nodeType === 'GROUP') {
                return type === 'inner' && drop?.nodeType === 'CATEGORY';
            }
            // CATEGORY 允许任意位置（根/前后/内部），但我们最终保存时也会按规则清洗
            return true;
        };

        // 处理节点拖拽
        const handleTemplateNodeDrop = (draggingNode, dropNode, dropType, ev) => {
            console.log('节点拖拽:', draggingNode, dropNode, dropType);
            // 限制：不能把分组拖到分组/用法下；分组必须在大类下
            try {
                const drag = draggingNode.data;
                const drop = dropNode.data;
                if (drag.nodeType === 'GROUP' && drop.nodeType !== 'CATEGORY' && dropNode.parent) {
                    ElMessage.warning('分组只能位于大类下');
                    throw new Error('invalid_drop');
                }
            } catch {}
        };

        // ==================== 右键菜单功能 ====================

        // 隐藏右键菜单
        const hideContextMenu = (clearData = true) => {
            contextMenu.visible = false;
            if (clearData) {
                contextMenu.currentNode = null;
                contextMenu.currentData = null;
                contextMenu.currentTreeNode = null;
            }
        };

        // 处理模板节点右键菜单
        const handleTemplateNodeContextMenu = (event, data, node) => {
            event.preventDefault();

            // 确保我们有正确的数据
            const nodeData = data || (node ? node.data : null);

            if (!nodeData) {
                ElMessage.error('无法获取节点数据');
                return;
            }

            // 大类节点：显示菜单；分组节点：仅允许编辑/删除，不显示"添加分组"
            contextMenu.visible = true;
            contextMenu.x = event.clientX;
            contextMenu.y = event.clientY;
            contextMenu.type = 'template';
            contextMenu.currentNode = node;
            contextMenu.currentData = nodeData;
            contextMenu.currentTreeNode = node;
        };

        // 处理实例节点右键菜单
        const handleInstanceNodeContextMenu = (event, data, node) => {
            event.preventDefault();

            // 确保我们有正确的数据
            const nodeData = data || (node ? node.data : null);

            if (!nodeData) {
                ElMessage.error('无法获取节点数据');
                return;
            }

            contextMenu.visible = true;
            contextMenu.x = event.clientX;
            contextMenu.y = event.clientY;
            contextMenu.type = 'instance';
            contextMenu.currentNode = node;
            contextMenu.currentData = nodeData;
            contextMenu.currentTreeNode = node;
        };

        // 处理实例节点点击事件
        const handleInstanceNodeClick = async (data, node) => {
            // 如果是用法节点，直接在窗口内显示详情弹窗
            if (data.nodeType === 'USAGE') {
                // 仅在点击用法时打开详情弹窗；实际数据在切换到相应Tab时再查询
                    const usageId = data.usageId || data.relatedUsageId || data.id;
                if (!usageId) {
                    ElMessage.warning('该用法节点未包含有效的用法ID');
                    return;
                }
                        const usageRow = {
                            id: usageId,
                    usageName: data.nodeName,
                    status: 'ENABLED',
                    createdTime: null,
                    updatedTime: null,
                    explodedViewImg: null
                };
                        await viewUsageDetail(usageRow);
            }
            
            // 记录所选类别/分组，便于快捷新增
            if (data.nodeType === 'GROUP') {
                selectedGroupNode.value = data;
                selectedCategoryNode.value = null; // 选中分组时禁用“新增分组”按钮
            } else if (data.nodeType === 'CATEGORY') {
                selectedCategoryNode.value = data;
                selectedGroupNode.value = null;
                // 选中大类时预加载该大类下的系统分组，供“新增分组”弹窗使用
                try {
                    const cid = data.categoryId || data.id;
                    if (cid) {
                        await loadSysGroupsByCategory(cid);
                    }
                } catch (e) { console.warn('预加载分组失败', e); }
            } else {
                selectedCategoryNode.value = null;
                selectedGroupNode.value = null;
            }
        };

        // 供树组件直接使用的 click 处理（与现有 handle 保持一致）
        const onInstanceTreeNodeClick = (data, node) => {
            handleInstanceNodeClick(data, node);
        };

        // 在当前选中的系统大类下新增分组
        const showAddGroupUnderSelectedCategory = async () => {
            if (isActiveInstanceVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                return;
            }

            if (!selectedCategoryNode.value) {
                ElMessage.info('请先选择一个系统大类节点');
                return;
            }
            const parentData = selectedCategoryNode.value;
            // 计算在该大类下的新分组排序
            const siblings = Array.isArray(parentData.children) ? parentData.children.filter(n => n.nodeType === 'GROUP') : [];
            const maxSortOrder = siblings.length > 0 ? Math.max(...siblings.map(child => child.sortOrder || 0)) : 0;
            const newSortOrder = maxSortOrder + 1;
            // 明确设置对话框的大类ID，填充“所属大类”展示
            const cid = parentData.categoryId || parentData.id;
            nodeDialog.form.categoryId = cid || null;
            // 打开前预加载该大类下的系统分组供下拉选择
            if (cid) {
                try { await loadSysGroupsByCategory(cid); } catch {}
            }
            await showAddNodeDialog(parentData, 'GROUP', newSortOrder);
        };

        // 从选中的分组节点打开"新建用法"并自动填充必要信息
        const showCreateUsageFromGroup = () => {
            if (isActiveInstanceVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                return;
            }

            if (!selectedGroupNode.value) return;
            usageDialog.isEdit = false;
            usageDialog.fromGroup = true;
            usageDialog.visible = true;
            usageDialog.form = {
                usageName: '',
                // 自动填充：实例ID取树所属实例
                instanceId: instanceDetailDialog.data?.id || instanceDetailDialog.data?.instanceId || null,
                // 从分组节点带入
                parentGroupNodeId: selectedGroupNode.value.id || null,
                groupId: selectedGroupNode.value.groupId || null,
                sortOrder: 1,
                explodedViewFile: null,
                creator: currentUser.value,
                combinations: []
            };
        };

        // 添加子节点
        const addChildNode = async () => {
            // 检查是否是启用版本
            if (contextMenu.type === 'instance' && isActiveInstanceVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                hideContextMenu(false);
                return;
            }

            // 仅允许在系统大类节点下新增节点（分组）
            const parentData = contextMenu.currentData;
            hideContextMenu(false);
            try {
                if (!parentData) {
                    ElMessage.error('无法获取父节点信息，请重新右键点击节点');
                    return;
                }
                if (parentData.nodeType !== 'CATEGORY') {
                    ElMessage.info('只有系统大类支持新增节点');
                    return;
                }
                const siblings = parentData.children || [];
                const maxSortOrder = siblings.length > 0 ? Math.max(...siblings.map(child => child.sortOrder || 0)) : 0;
                const newSortOrder = maxSortOrder + 1;
                await showAddNodeDialog(parentData, 'GROUP', newSortOrder);
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('添加子节点失败:', error);
                    ElMessage.error('添加子节点失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 编辑当前节点
        const editCurrentNode = async () => {
            // 检查是否是启用版本
            if (contextMenu.type === 'instance' && isActiveInstanceVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                hideContextMenu(false);
                return;
            }

            const currentData = contextMenu.currentData;
            hideContextMenu(false);

            try {
                const result = await ElMessageBox.prompt('请输入新的节点名称', '编辑节点', {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    inputPattern: /^.+$/,
                    inputErrorMessage: '节点名称不能为空',
                    inputValue: currentData.nodeName
                });

                const newNodeName = result.value;
                currentData.nodeName = newNodeName;

                // 调用API更新节点
                await updateNodeToServer(currentData, contextMenu.type);

                ElMessage.success('编辑节点成功');
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('编辑节点失败:', error);
                    ElMessage.error('编辑节点失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 删除当前节点
        const deleteCurrentNode = async () => {
            // 检查是否是启用版本
            if (contextMenu.type === 'instance' && isActiveInstanceVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                hideContextMenu(false);
                return;
            }

            const currentData = contextMenu.currentData;
            const currentTreeNode = contextMenu.currentTreeNode;
            hideContextMenu(false);

            try {
                await ElMessageBox.confirm(
                    `确定要删除节点"${currentData.nodeName}"吗？删除后其所有子节点也将被删除。`,
                    '删除确认',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                // 先调用API删除节点
                await deleteNodeFromServer(currentData, contextMenu.type);

                // API调用成功后，刷新树数据以确保显示最新状态
                await refreshTreeData(contextMenu.type);

                ElMessage.success('删除节点成功');
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('删除节点失败:', error);
                    ElMessage.error('删除节点失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 上移节点
        const moveNodeUp = () => {
            // 检查是否是启用版本
            if (contextMenu.type === 'instance' && isActiveInstanceVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                hideContextMenu(false);
                return;
            }

            const currentData = contextMenu.currentData;
            const currentTreeNode = contextMenu.currentTreeNode;
            hideContextMenu(false);
            moveNode(-1, currentData, currentTreeNode);
        };

        // 下移节点
        const moveNodeDown = () => {
            // 检查是否是启用版本
            if (contextMenu.type === 'instance' && isActiveInstanceVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                hideContextMenu(false);
                return;
            }

            const currentData = contextMenu.currentData;
            const currentTreeNode = contextMenu.currentTreeNode;
            hideContextMenu(false);
            moveNode(1, currentData, currentTreeNode);
        };

        // 移动节点
        const moveNode = async (direction, currentData, currentTreeNode) => {
            try {
                const parentNode = currentTreeNode.parent;

                let siblings;
                let parentId = null;

                if (parentNode && parentNode.data && parentNode.data.children) {
                    siblings = parentNode.data.children;
                    parentId = parentNode.data.id;
                } else {
                    // 根节点
                    siblings = contextMenu.type === 'template'
                        ? templateDetailDialog.data.nodeTree
                        : instanceDetailDialog.data.nodeTree;
                    parentId = null;
                }

                const currentIndex = siblings.findIndex(node => node.id === currentData.id);
                const newIndex = currentIndex + direction;

                if (newIndex >= 0 && newIndex < siblings.length) {
                    // 计算新的排序序号（目标位置的排序号）
                    const newSortOrder = newIndex + 1;

                    console.log(`移动节点: ${currentData.nodeName}, 从位置 ${currentIndex + 1} 到位置 ${newSortOrder}`);

                    // 调用API移动节点
                    await moveNodeToServer(currentData.id, parentId, newSortOrder, contextMenu.type);

                    // API调用成功后，重新获取最新数据以确保显示正确
                    await refreshTreeData(contextMenu.type);

                    ElMessage.success(direction === -1 ? '上移成功' : '下移成功');
                } else {
                    ElMessage.warning('无法移动到该位置');
                }
            } catch (error) {
                console.error('移动节点失败:', error);
                ElMessage.error('移动节点失败: ' + (error.message || '未知错误'));
            }
        };

        // 调用移动节点API
        const moveNodeToServer = async (nodeId, newParentId, sortOrder, type) => {
            console.log('调用移动节点API:', { nodeId, newParentId, sortOrder, type });

            // 检查是否是启用版本
            if (type === 'instance' && isActiveInstanceVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                return;
            }

            const requestData = {
                nodeId: nodeId,
                newParentId: newParentId,
                sortOrder: sortOrder
            };

            try {
                if (type === 'template') {
                    // 调用模板移动节点API
                    await request('/api/v1/structure/template/move_node', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/json',
                        },
                        body: JSON.stringify(requestData)
                    });
                } else {
                    // 调用实例移动节点API
                    await request('/api/v1/structure/instance/move_node', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/json',
                        },
                        body: JSON.stringify(requestData)
                    });
                }
                console.log('移动节点API调用成功');
            } catch (error) {
                console.error('移动节点API调用失败:', error);
                throw error;
            }
        };

        // 刷新树数据
        const refreshTreeData = async (type) => {
            try {
                console.log('刷新树数据:', type);

                if (type === 'template') {
                    // 重新获取模板详情数据
                    const templateId = templateDetailDialog.data.id;
                    const data = await request(`/api/v1/structure/template/get_template_detail?templateId=${templateId}`);
                    templateDetailDialog.data = data;
                    console.log('模板树数据刷新成功');
                } else {
                    // 重新获取实例详情数据
                    const instanceId = instanceDetailDialog.data.id;
                    const data = await request(`/api/v1/structure/instance/get_instance_detail?instanceId=${instanceId}`);
                    instanceDetailDialog.data = data;
                    console.log('实例树数据刷新成功');
                }
            } catch (error) {
                console.error('刷新树数据失败:', error);
                ElMessage.error('刷新数据失败: ' + (error.message || '未知错误'));
            }
        };

        // 添加模板根节点
        const addTemplateRootNode = async () => {
            try {
                // 计算排序序号
                const currentRoots = templateDetailDialog.data.nodeTree || [];
                const maxSortOrder = currentRoots.length > 0 ? Math.max(...currentRoots.map(node => node.sortOrder || 0)) : 0;
                const newSortOrder = maxSortOrder + 1;

                // 设置上下文
                contextMenu.type = 'template';

                // 显示添加节点对话框
                await showAddNodeDialog(null, 'CATEGORY', newSortOrder);

            } catch (error) {
                console.error('添加根节点失败:', error);
                ElMessage.error('添加根节点失败: ' + (error.message || '未知错误'));
            }
        };

        // 处理模板节点点击事件
        const handleTemplateNodeClick = (nodeData) => {
            selectedTemplateNode.value = nodeData;
            console.log('选中模板节点:', nodeData);
        };

        // 在选中的大类节点下添加分组节点
        const addTemplateGroupNode = async () => {
            try {
                // 检查是否是启用版本
                if (isActiveTemplateVersion.value) {
                    ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                    return;
                }

                if (!selectedTemplateNode.value || selectedTemplateNode.value.nodeType !== 'CATEGORY') {
                    ElMessage.warning('请先选择一个大类节点');
                    return;
                }

                // 检查是否有 originId
                if (!selectedTemplateNode.value.originId) {
                    ElMessage.error('选中的大类节点缺少 originId');
                    return;
                }

                // 查找选中节点的子节点
                const findChildren = (nodes, parentId) => {
                    let children = [];
                    for (const node of nodes) {
                        if (node.parentId === parentId) {
                            children.push(node);
                        }
                        if (node.children && node.children.length > 0) {
                            children = children.concat(findChildren(node.children, parentId));
                        }
                    }
                    return children;
                };

                const currentChildren = findChildren(
                    templateDetailDialog.data.nodeTree || [], 
                    selectedTemplateNode.value.id
                );
                const maxSortOrder = currentChildren.length > 0 ? 
                    Math.max(...currentChildren.map(node => node.sortOrder || 0)) : 0;
                const newSortOrder = maxSortOrder + 1;

                // 设置上下文
                contextMenu.type = 'template';

                // 显示添加节点对话框，传递完整的父节点信息
                await showAddNodeDialog(selectedTemplateNode.value, 'GROUP', newSortOrder);

            } catch (error) {
                console.error('添加分组节点失败:', error);
                ElMessage.error('添加分组节点失败: ' + (error.message || '未知错误'));
            }
        };

        // 添加实例根节点
        const addInstanceRootNode = async () => {
            try {
                if (isActiveInstanceVersion.value) {
                    ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                    return;
                }

                // 计算排序序号
                const currentRoots = instanceDetailDialog.data.nodeTree || [];
                const maxSortOrder = currentRoots.length > 0 ? Math.max(...currentRoots.map(node => node.sortOrder || 0)) : 0;
                const newSortOrder = maxSortOrder + 1;

                // 设置上下文
                contextMenu.type = 'instance';

                // 显示添加节点对话框
                await showAddNodeDialog(null, 'CATEGORY', newSortOrder);

            } catch (error) {
                console.error('添加根节点失败:', error);
                ElMessage.error('添加根节点失败: ' + (error.message || '未知错误'));
            }
        };

        // 树组件引用
        const templateTreeRef = ref(null);
        const instanceTreeRef = ref(null);

        // 展开所有模板节点
        const expandAllTemplateNodes = () => {
            if (templateTreeRef.value) {
                // 获取所有节点并展开
                const allNodes = getAllTreeNodes(templateDetailDialog.data.nodeTree);
                allNodes.forEach(node => {
                    templateTreeRef.value.setExpanded(node.id, true);
                });
                console.log('展开所有模板节点');
            }
        };

        // 收起所有模板节点
        const collapseAllTemplateNodes = () => {
            if (templateTreeRef.value) {
                // 获取所有节点并收起
                const allNodes = getAllTreeNodes(templateDetailDialog.data.nodeTree);
                allNodes.forEach(node => {
                    templateTreeRef.value.setExpanded(node.id, false);
                });
                console.log('收起所有模板节点');
            }
        };

        // 展开所有实例节点
        const expandAllInstanceNodes = () => {
            if (instanceTreeRef.value) {
                // 获取所有节点并展开
                const allNodes = getAllTreeNodes(instanceDetailDialog.data.nodeTree);
                allNodes.forEach(node => {
                    instanceTreeRef.value.setExpanded(node.id, true);
                });
                console.log('展开所有实例节点');
            }
        };

        // 收起所有实例节点
        const collapseAllInstanceNodes = () => {
            if (instanceTreeRef.value) {
                // 获取所有节点并收起
                const allNodes = getAllTreeNodes(instanceDetailDialog.data.nodeTree);
                allNodes.forEach(node => {
                    instanceTreeRef.value.setExpanded(node.id, false);
                });
                console.log('收起所有实例节点');
            }
        };

        // 递归获取所有树节点
        const getAllTreeNodes = (nodes) => {
            let allNodes = [];
            if (!nodes) return allNodes;

            nodes.forEach(node => {
                allNodes.push(node);
                if (node.children && node.children.length > 0) {
                    allNodes = allNodes.concat(getAllTreeNodes(node.children));
                }
            });
            return allNodes;
        };

        // 保存节点到服务器（模拟）
        const saveNodeToServer = async (nodeData, parentData, type) => {
            console.log('保存节点到服务器:', nodeData, parentData, type);
            // 这里可以调用实际的API来保存节点
            // 例如：await request('/api/v1/structure/template/add_node', { ... })
        };

        // 更新节点到服务器（模拟）
        const updateNodeToServer = async (nodeData, type) => {
            console.log('更新节点到服务器:', nodeData, type);
            // 这里可以调用实际的API来更新节点
            // 例如：await request('/api/v1/structure/template/update_node', { ... })
        };

        // 删除节点从服务器
        const deleteNodeFromServer = async (nodeData, type) => {
            console.log('从服务器删除节点:', nodeData, type);

            // 检查是否是启用版本
            if (type === 'instance' && isActiveInstanceVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                return;
            }

            try {
                if (type === 'template') {
                    // 调用模板删除节点API
                    await request('/api/v1/structure/template/delete_node', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded',
                        },
                        body: `nodeId=${nodeData.id}`
                    });
                } else {
                    // 调用实例删除节点API
                    await request('/api/v1/structure/instance/delete_node', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded',
                        },
                        body: `nodeId=${nodeData.id}`
                    });
                }
                console.log('删除节点API调用成功');
            } catch (error) {
                console.error('删除节点API调用失败:', error);
                throw error; // 重新抛出错误，让调用方处理
            }
        };

        // 显示添加节点对话框
        const showAddNodeDialog = async (parentData, nodeType, sortOrder) => {
            // 检查是否是启用版本
            const isTemplate = (contextMenu.type || 'template') === 'template';
            if (!isTemplate && isActiveInstanceVersion.value) {
                ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                return;
            }

            // 仅允许添加 CATEGORY 作为根节点，或在大类下添加 GROUP
            if (!parentData) {
                nodeType = 'CATEGORY';
            } else if (parentData.nodeType === 'CATEGORY') {
                nodeType = 'GROUP';
            } else {
                ElMessage.warning('只能在大类下添加分组');
                return;
            }

            nodeDialog.visible = true;
            nodeDialog.isEdit = false;
            nodeDialog.type = contextMenu.type;
            nodeDialog.parentData = parentData;

            // 对于模板管理，保存大类名称用于显示
            if (nodeType === 'GROUP' && parentData && contextMenu.type === 'template') {
                nodeDialog.categoryName = parentData.nodeName;
                nodeDialog.categoryNameEn = parentData.nodeNameEn;
            } else {
                nodeDialog.categoryName = null;
                nodeDialog.categoryNameEn = null;
            }

            Object.assign(nodeDialog.form, {
                nodeName: '',
                nodeNameEn: '',
                nodeType: nodeType,
                id: null,
                sortOrder: sortOrder,
                categoryId: parentData && parentData.nodeType === 'CATEGORY' ? parentData.originId || parentData.categoryId || parentData.id : null
            });

            // 加载下拉数据
            try {
                if (nodeType === 'CATEGORY') {
                    // 添加大类根节点时，加载所有大类
                    await loadSysCategories();
                } else if (nodeType === 'GROUP' && parentData) {
                    // 添加分组节点时，只根据父节点的 originId 加载该大类下的分组
                    const categoryOriginId = parentData.originId;
                    if (!categoryOriginId) {
                        ElMessage.error('父节点缺少 originId，无法加载分组列表');
                        return;
                    }
                    console.log(`根据大类 originId=${categoryOriginId} 加载分组列表`);
                    await loadSysGroupsByCategory(categoryOriginId);
                }
            } catch (error) {
                console.error('加载下拉数据失败:', error);
                ElMessage.error('加载数据失败: ' + (error.message || '未知错误'));
            }
        };

        // 根据选择的大类/分组自动填充（实例节点对话框）
        const onSelectCategoryForInstanceNode = (categoryId) => {
            try {
                const cat = (sysCategories.value || []).find(c => c.id === categoryId);
                nodeDialog.form.nodeName = cat?.categoryName || '';
                nodeDialog.form.nodeNameEn = cat?.categoryNameEn || null;
            } catch {}
        };

        const onSelectGroupForInstanceNode = (groupId) => {
            try {
                const grp = (sysGroups.value || []).find(g => g.id === groupId);
                nodeDialog.form.nodeName = grp?.groupName || '';
                nodeDialog.form.nodeNameEn = grp?.groupNameEn || null;
            } catch {}
        };

        // 提交节点
        const submitNode = async () => {
            nodeDialog.loading = true;
            try {
                const formData = nodeDialog.form;
                const parentData = nodeDialog.parentData;
                const isTemplate = nodeDialog.type === 'template';

                // 检查是否是启用版本
                if (!isTemplate && isActiveInstanceVersion.value) {
                    ElMessage.warning('不能修改当前启用版本，请先创建新版本进行编辑');
                    nodeDialog.loading = false;
                    return;
                }

                // 构建API请求参数
                const requestData = {
                    nodeName: formData.nodeName,
                    nodeNameEn: formData.nodeNameEn || null,
                    nodeType: formData.nodeType,
                    sortOrder: formData.sortOrder
                };

                // 模板和实例使用不同的参数结构
                if (isTemplate) {
                    // 模板：使用 originId（指向系统大类或系统分组）
                    if (formData.nodeType === 'CATEGORY') {
                        requestData.originId = formData.id; // 系统大类ID
                    } else if (formData.nodeType === 'GROUP') {
                        requestData.originId = formData.id; // 系统分组ID
                    }
                } else {
                    // 实例：使用 categoryId、groupId、usageId
                    requestData.creator = '管理员';
                    if (formData.nodeType === 'CATEGORY') {
                        requestData.categoryId = formData.id;
                        requestData.groupId = null;
                        requestData.usageId = null;
                    } else if (formData.nodeType === 'GROUP') {
                        requestData.categoryId = null;
                        requestData.groupId = formData.id;
                        requestData.usageId = null;
                    } else if (formData.nodeType === 'USAGE') {
                        requestData.categoryId = null;
                        requestData.groupId = null;
                        requestData.usageId = formData.id;
                    }
                }

                // 设置父节点ID和模板/实例ID
                if (isTemplate) {
                    requestData.templateId = templateDetailDialog.data.id;
                    requestData.parentNodeId = parentData ? parentData.id : null;

                    // 调用模板添加节点API
                    const response = await request('/api/v1/structure/template/add_node', {
                        method: 'POST',
                        body: JSON.stringify(requestData)
                    });

                    // 添加到前端树结构
                    const newNode = {
                        id: response.id,
                        nodeName: response.nodeName,
                        nodeNameEn: response.nodeNameEn,
                        nodeType: response.nodeType,
                        sortOrder: response.sortOrder,
                        children: []
                    };

                    if (parentData) {
                        if (!parentData.children) parentData.children = [];
                        parentData.children.push(newNode);
                    } else {
                        if (!templateDetailDialog.data.nodeTree) templateDetailDialog.data.nodeTree = [];
                        templateDetailDialog.data.nodeTree.push(newNode);
                    }
                } else {
                    requestData.instanceId = instanceDetailDialog.data.id;
                    requestData.parentNodeId = parentData ? parentData.id : null;

                    // 调用实例添加节点API
                    const response = await request('/api/v1/structure/instance/add_node', {
                        method: 'POST',
                        body: JSON.stringify(requestData)
                    });

                    // 添加到前端树结构
                    const newNode = {
                        id: response.id,
                        nodeName: response.nodeName,
                        nodeNameEn: response.nodeNameEn,
                        nodeType: response.nodeType,
                        sortOrder: response.sortOrder,
                        children: []
                    };

                    if (parentData) {
                        if (!parentData.children) parentData.children = [];
                        parentData.children.push(newNode);
                    } else {
                        if (!instanceDetailDialog.data.nodeTree) instanceDetailDialog.data.nodeTree = [];
                        instanceDetailDialog.data.nodeTree.push(newNode);
                    }
                }

                nodeDialog.visible = false;

                // 刷新树数据以确保显示最新状态
                await refreshTreeData(nodeDialog.type);

                ElMessage.success('添加节点成功');

            } catch (error) {
                console.error('添加节点失败:', error);
                ElMessage.error('添加节点失败: ' + (error.message || '未知错误'));
            } finally {
                nodeDialog.loading = false;
            }
        };

        // ==================== 实例管理方法 ====================

        // 查询实例列表
        const queryInstances = async () => {
            instanceLoading.value = true;
            try {
                console.log('查询实例列表，查询条件:', instanceQuery);
                const data = await request('/api/v1/structure/instance/query_instances', {
                    method: 'POST',
                    body: JSON.stringify({
                        instanceCode: instanceQuery.instanceCode || null,
                        nameKeyword: instanceQuery.nameKeyword || null,
                        status: instanceQuery.status || null,
                        seriesId: null,
                        modelId: null,
                        pageNo: 1,
                        pageSize: 1000
                    })
                });

                console.log('实例API返回的原始数据:', data);
                console.log('数据类型:', typeof data);
                console.log('是否为数组:', Array.isArray(data));
                if (data && typeof data === 'object') {
                    console.log('数据的所有键:', Object.keys(data));
                }

                // 处理分页数据 - 根据实际API响应结构调整
                let instanceList = [];
                if (data && Array.isArray(data.instances)) {
                    instanceList = data.instances;
                    console.log('使用 data.instances，数量:', instanceList.length);
                } else if (data && Array.isArray(data.records)) {
                    instanceList = data.records;
                    console.log('使用 data.records，数量:', instanceList.length);
                } else if (data && Array.isArray(data.list)) {
                    instanceList = data.list;
                    console.log('使用 data.list，数量:', instanceList.length);
                } else if (data && Array.isArray(data.data)) {
                    instanceList = data.data;
                    console.log('使用 data.data，数量:', instanceList.length);
                } else if (Array.isArray(data)) {
                    instanceList = data;
                    console.log('直接使用 data 数组，数量:', instanceList.length);
                } else {
                    instanceList = [];
                    console.log('无法解析数据结构，设置为空数组');
                }

                instances.value = instanceList;
                console.log('最终设置的实例列表:', instances.value);
                console.log('查询实例列表成功，共', instances.value.length, '条记录');
            } catch (error) {
                console.error('查询实例列表失败:', error);
                instances.value = [];
            } finally {
                instanceLoading.value = false;
            }
        };

        // 清空实例查询条件
        const clearInstanceQuery = () => {
            instanceQuery.instanceCode = '';
            instanceQuery.nameKeyword = '';
            instanceQuery.status = '';
            queryInstances();
        };

        // 加载可用模板列表
        const loadAvailableTemplates = async () => {
            try {
                const data = await request('/api/v1/structure/template/query_templates', {
                    method: 'POST',
                    body: JSON.stringify({
                        templateCode: null,
                        status: 'ENABLED', // 只加载启用的模板
                        nameKeyword: null,
                        pageNo: 1,
                        pageSize: 1000
                    })
                });

                console.log('加载可用模板API返回数据:', data);

                // 处理分页数据 - 根据实际API响应结构调整
                if (data && Array.isArray(data.templates)) {
                    availableTemplates.value = data.templates;
                    console.log('使用 data.templates，数量:', availableTemplates.value.length);
                } else if (data && Array.isArray(data.records)) {
                    availableTemplates.value = data.records;
                    console.log('使用 data.records，数量:', availableTemplates.value.length);
                } else if (data && Array.isArray(data.list)) {
                    availableTemplates.value = data.list;
                    console.log('使用 data.list，数量:', availableTemplates.value.length);
                } else if (Array.isArray(data)) {
                    availableTemplates.value = data;
                    console.log('使用 data 数组，数量:', availableTemplates.value.length);
                } else {
                    availableTemplates.value = [];
                    console.warn('无法解析模板数据，数据结构:', data);
                }
            } catch (error) {
                console.error('加载可用模板失败:', error);
                availableTemplates.value = [];
            }
        };

        // 显示创建实例对话框
        const showCreateInstanceDialog = async () => {
            await loadAvailableTemplates();
            instanceDialog.visible = true;
            instanceDialog.isEdit = false;
            Object.assign(instanceDialog.form, {
                instanceId: null,
                templateId: null,
                instanceCode: '',
                instanceName: '',
                instanceDesc: '',
                seriesId: null,
                modelId: null,
                instanceVersion: '',
                creator: '管理员'
            });
        };

        // 模板选择变化处理
        const onTemplateChange = (templateId) => {
            console.log('选择模板:', templateId);
            // 可以在这里根据模板自动填充一些信息
        };

        // 选择系统大类/分组时自动填充节点中英文名
        const onSelectCategoryForNode = (cid) => {
            const cat = (sysCategories.value || []).find(c => c.id === (cid ?? templateNodeDialog.form.categoryId));
            if (cat) {
                templateNodeDialog.form.nodeName = cat.categoryName || '';
                templateNodeDialog.form.nodeNameEn = cat.categoryNameEn || '';
            }
        };
        const onSelectGroupForNode = (gid) => {
            const grp = (sysGroups.value || []).find(g => g.id === (gid ?? templateNodeDialog.form.groupId));
            if (grp) {
                templateNodeDialog.form.nodeName = grp.groupName || '';
                templateNodeDialog.form.nodeNameEn = grp.groupNameEn || '';
            }
        };

        // 编辑实例（创建新版本）
        const editInstance = async (row) => {
            try {
                // 如果状态是DRAFT，直接查看详情
                if (row.status === 'DRAFT') {
                    await viewInstanceDetail(row);
                    return;
                }

                // 如果状态不是DRAFT，提示创建新版本
                await ElMessageBox.confirm(
                    '编辑实例将创建新版本，原版本不受影响。是否继续？',
                    '创建新版本',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'info'
                    }
                );

                ElMessage.info('正在创建新版本...');
                const data = await request(`/api/v1/structure/instance/create_version_from_instance?instanceId=${row.id}`, {
                    method: 'POST'
                });

                if (data && data.id) {
                    ElMessage.success('新版本创建成功');
                    await queryInstances();
                    // 打开新版本的详情
                    await viewInstanceDetail({ id: data.id });
                } else {
                    ElMessage.error('创建新版本失败：返回数据格式错误');
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('创建新版本失败:', error);
                    ElMessage.error('创建新版本失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 复制实例（保留原有功能，但提示使用编辑功能）
        const copyInstance = async (row) => {
            ElMessageBox.alert(
                '请使用"编辑"功能创建新版本。编辑时会自动创建新版本，原版本不受影响。',
                '提示',
                { type: 'info' }
            );
        };

        // 显示实例版本管理对话框
        const showInstanceVersionManageDialog = async (row) => {
            try {
                instanceVersionManageDialog.instanceCode = row.instanceCode;
                instanceVersionManageDialog.loading = true;
                instanceVersionManageDialog.visible = true;
                
                const data = await request(`/api/v1/structure/instance/find_all_versions?instanceCode=${encodeURIComponent(row.instanceCode)}`);
                instanceVersionManageDialog.versions = Array.isArray(data) ? data : [];
                console.log('查询所有版本成功，数量:', instanceVersionManageDialog.versions.length);
            } catch (error) {
                console.error('查询所有版本失败:', error);
                ElMessage.error('查询所有版本失败: ' + (error.message || '未知错误'));
                instanceVersionManageDialog.versions = [];
            } finally {
                instanceVersionManageDialog.loading = false;
            }
        };

        // 启用实例版本
        const activateInstanceVersion = async (instanceId) => {
            try {
                await ElMessageBox.confirm(
                    '确定要启用此版本吗？启用后，当前启用的版本将被禁用。',
                    '启用版本',
                    {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                ElMessage.info('正在启用版本...');
                await request(`/api/v1/structure/instance/activate_version?instanceId=${instanceId}`, {
                    method: 'POST'
                });

                ElMessage.success('启用版本成功');
                    await queryInstances();

                // 如果版本管理对话框打开，刷新版本列表
                if (instanceVersionManageDialog.visible) {
                    const instanceCode = instanceVersionManageDialog.instanceCode;
                    const data = await request(`/api/v1/structure/instance/find_all_versions?instanceCode=${encodeURIComponent(instanceCode)}`);
                    instanceVersionManageDialog.versions = Array.isArray(data) ? data : [];
                }
                // 如果实例详情对话框打开，刷新详情
                if (instanceDetailDialog.visible && instanceDetailDialog.data && instanceDetailDialog.data.id === instanceId) {
                    const updatedData = await request(`/api/v1/structure/instance/get_instance_detail?instanceId=${instanceId}`);
                    instanceDetailDialog.data = updatedData;
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('启用版本失败:', error);
                    ElMessage.error('启用版本失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 禁用实例版本
        const disableInstanceVersion = async (instanceId) => {
            try {
                await ElMessageBox.confirm(
                    '确定要禁用此版本吗？',
                    '禁用版本',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                ElMessage.info('正在禁用版本...');
                await request(`/api/v1/structure/instance/disable_version?instanceId=${instanceId}`, {
                    method: 'POST'
                });

                ElMessage.success('禁用版本成功');
                await queryInstances();

                // 如果版本管理对话框打开，刷新版本列表
                if (instanceVersionManageDialog.visible) {
                    const instanceCode = instanceVersionManageDialog.instanceCode;
                    const data = await request(`/api/v1/structure/instance/find_all_versions?instanceCode=${encodeURIComponent(instanceCode)}`);
                    instanceVersionManageDialog.versions = Array.isArray(data) ? data : [];
                }
                // 如果实例详情对话框打开，刷新详情
                if (instanceDetailDialog.visible && instanceDetailDialog.data && instanceDetailDialog.data.id === instanceId) {
                    const updatedData = await request(`/api/v1/structure/instance/get_instance_detail?instanceId=${instanceId}`);
                    instanceDetailDialog.data = updatedData;
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('禁用版本失败:', error);
                    ElMessage.error('禁用版本失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 删除实例版本
        const deleteInstanceVersion = async (instanceId) => {
            try {
                await ElMessageBox.confirm(
                    '确定要删除此版本吗？删除后无法恢复。',
                    '删除版本',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                ElMessage.info('正在删除版本...');
                await request(`/api/v1/structure/instance/delete_version?instanceId=${instanceId}`, {
                    method: 'POST'
                });

                ElMessage.success('删除版本成功');
                await queryInstances();

                // 如果版本管理对话框打开，刷新版本列表
                if (instanceVersionManageDialog.visible) {
                    const instanceCode = instanceVersionManageDialog.instanceCode;
                    const data = await request(`/api/v1/structure/instance/find_all_versions?instanceCode=${encodeURIComponent(instanceCode)}`);
                    instanceVersionManageDialog.versions = Array.isArray(data) ? data : [];
                }
                // 如果实例详情对话框打开且删除的是当前查看的版本，关闭对话框
                if (instanceDetailDialog.visible && instanceDetailDialog.data && instanceDetailDialog.data.id === instanceId) {
                    instanceDetailDialog.visible = false;
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('删除版本失败:', error);
                    ElMessage.error('删除版本失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 检查实例是否是启用版本（计算属性）
        const isActiveInstanceVersion = computed(() => {
            if (!instanceDetailDialog.data) return false;
            return instanceDetailDialog.data.status === 'ENABLED';
        });

        // 删除实例
        const deleteInstance = async (row) => {
            try {
                await ElMessageBox.confirm(
                    `确定要删除实例"${row.instanceName}"吗？删除后可以在"仅已删除"状态中恢复。`,
                    '删除确认',
                    {
                        confirmButtonText: '确定删除',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                ElMessage.info('正在删除实例...');
                await request(`/api/v1/structure/instance/delete_instance?instanceId=${row.id}`, {
                    method: 'POST'
                });

                ElMessage.success('删除成功，可在"仅已删除"状态中恢复');
                await queryInstances();

                // 如果实例详情对话框打开且删除的是当前查看的实例，关闭对话框
                if (instanceDetailDialog.visible && instanceDetailDialog.data && instanceDetailDialog.data.id === row.id) {
                    instanceDetailDialog.visible = false;
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('删除实例失败:', error);
                    ElMessage.error('删除失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 恢复实例
        const restoreInstance = async (row) => {
            try {
                await ElMessageBox.confirm(
                    `确定要恢复实例"${row.instanceName}"吗？恢复后实例将重新可用。`,
                    '恢复确认',
                    {
                        confirmButtonText: '确定恢复',
                        cancelButtonText: '取消',
                        type: 'info'
                    }
                );

                ElMessage.info('正在恢复实例...');
                await request(`/api/v1/structure/instance/restore_instance?instanceId=${row.id}`, {
                    method: 'POST'
                });

                ElMessage.success('恢复成功');
                await queryInstances();

                // 如果实例详情对话框打开，刷新详情
                if (instanceDetailDialog.visible && instanceDetailDialog.data && instanceDetailDialog.data.id === row.id) {
                    const updatedData = await request(`/api/v1/structure/instance/get_instance_detail?instanceId=${row.id}`);
                    instanceDetailDialog.data = updatedData;
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('恢复实例失败:', error);
                    ElMessage.error('恢复失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 切换实例发布状态
        const toggleInstancePublish = async (row) => {
            const isPublished = row.isPublished;
            const action = isPublished ? '取消发布' : '发布';

            try {
                await ElMessageBox.confirm(
                    `确定要${action}实例"${row.instanceName}"吗？`,
                    `${action}确认`,
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                console.log(`${action}实例:`, row.id);

                if (isPublished) {
                    // 取消发布
                    await request(`/api/v1/structure/instance/unpublish_instance?instanceId=${row.id}`, {
                        method: 'POST'
                    });
                } else {
                    // 发布实例
                    await request('/api/v1/structure/instance/publish_instance', {
                        method: 'POST',
                        body: JSON.stringify({
                            instanceId: row.id,
                            effectiveTime: new Date().toISOString()
                        })
                    });
                }

                ElMessage.success(`${action}成功`);
                await queryInstances();

                // 如果实例详情对话框是打开的，并且是当前操作的实例，则刷新详情数据
                if (instanceDetailDialog.visible && instanceDetailDialog.data && instanceDetailDialog.data.id === row.id) {
                    const updatedData = await request(`/api/v1/structure/instance/get_instance_detail?instanceId=${row.id}`);

                    // 如果API返回的instanceName为空，使用列表中的instanceName
                    if (!updatedData.instanceName && row.instanceName) {
                        updatedData.instanceName = row.instanceName;
                    }

                    instanceDetailDialog.data = updatedData;
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error(`${action}实例失败:`, error);
                    ElMessage.error(`${action}失败: ` + (error.message || '未知错误'));
                }
            }
        };

        // 切换实例状态
        const toggleInstanceStatus = async (row) => {
            const newStatus = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED';
            const action = newStatus === 'ENABLED' ? '启用' : '禁用';

            try {
                await ElMessageBox.confirm(
                    `确定要${action}实例"${row.instanceName}"吗？`,
                    `${action}确认`,
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );

                console.log(`${action}实例:`, row.id);
                await request(`/api/v1/structure/instance/${newStatus === 'ENABLED' ? 'enable' : 'disable'}_instance?instanceId=${row.id}`, {
                    method: 'POST'
                });

                ElMessage.success(`${action}成功`);
                await queryInstances();

                // 如果实例详情对话框是打开的，并且是当前操作的实例，则刷新详情数据
                if (instanceDetailDialog.visible && instanceDetailDialog.data && instanceDetailDialog.data.id === row.id) {
                    const updatedData = await request(`/api/v1/structure/instance/get_instance_detail?instanceId=${row.id}`);

                    // 如果API返回的instanceName为空，使用列表中的instanceName
                    if (!updatedData.instanceName && row.instanceName) {
                        updatedData.instanceName = row.instanceName;
                    }

                    instanceDetailDialog.data = updatedData;
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error(`${action}实例失败:`, error);
                    ElMessage.error(`${action}失败: ` + (error.message || '未知错误'));
                }
            }
        };

        // 查看实例详情
        const viewInstanceDetail = async (row) => {
            try {
                const data = await request(`/api/v1/structure/instance/get_instance_detail?instanceId=${row.id}`);

                // 如果API返回的instanceName为空，使用列表中的instanceName
                if (!data.instanceName && row.instanceName) {
                    data.instanceName = row.instanceName;
                }

                instanceDetailDialog.data = data;
                instanceDetailDialog.instanceName = row.instanceName;
                instanceDetailDialog.visible = true;
            } catch (error) {
                console.error('获取实例详情失败:', error);
                ElMessage.error('获取详情失败: ' + (error.message || '未知错误'));
            }
        };

        // 实例对比
        const compareInstance = async (row) => {
            // 加载可用实例列表
            await queryInstances();
            availableInstances.value = instances.value;

            instanceCompareDialog.visible = true;
            instanceCompareDialog.instance1Id = row.id;
            instanceCompareDialog.instance2Id = null;
            instanceCompareDialog.compareData = null;
        };

        // 加载对比数据
        const loadCompareData = async () => {
            if (!instanceCompareDialog.instance1Id || !instanceCompareDialog.instance2Id) {
                instanceCompareDialog.compareData = null;
                return;
            }

            try {
                console.log('加载实例对比数据:', instanceCompareDialog.instance1Id, instanceCompareDialog.instance2Id);

                // 并行获取两个实例的详细信息和差异对比结果
                const [instance1Data, instance2Data, compareResult] = await Promise.all([
                    request(`/api/v1/structure/instance/get_instance_detail?instanceId=${instanceCompareDialog.instance1Id}`),
                    request(`/api/v1/structure/instance/get_instance_detail?instanceId=${instanceCompareDialog.instance2Id}`),
                    request(`/api/v1/structure/instance/compare_instances?instanceId1=${instanceCompareDialog.instance1Id}&instanceId2=${instanceCompareDialog.instance2Id}`, {
                        method: 'POST'
                    })
                ]);

                // 组合数据
                instanceCompareDialog.compareData = {
                    instance1: instance1Data,
                    instance2: instance2Data,
                    differences: compareResult
                };

                console.log('加载对比数据成功:', instanceCompareDialog.compareData);

                // 更新差异统计
                instanceCompareDialog.diffStats = {
                    added: compareResult.totalAdded || 0,
                    removed: compareResult.totalRemoved || 0,
                    modified: compareResult.totalModified || 0
                };
            } catch (error) {
                console.error('加载对比数据失败:', error);
                ElMessage.error('加载对比数据失败: ' + (error.message || '未知错误'));
                instanceCompareDialog.compareData = null;
            }
        };

        // 获取格式化的差异行数据
        const getFormattedDiffLines = (side) => {
            if (!instanceCompareDialog.compareData) return [];

            const { instance1, instance2, differences } = instanceCompareDialog.compareData;
            const lines = [];
            let lineNumber = 1;

            if (side === 'left' || side === 'unified') {
                // 处理左侧或统一视图的数据
                const processNode = (node, level = 0) => {
                    const indent = '  '.repeat(level);
                    const content = `${indent}${node.nodeName} [${node.nodeType}]`;

                    // 检查节点是否有差异
                    let diffType = 'context';
                    let indicator = ' ';

                    if (differences.removed && differences.removed.some(r => r.nodeId === node.nodeId)) {
                        diffType = 'removed';
                        indicator = '-';
                    } else if (differences.modified && differences.modified.some(m => m.nodeId === node.nodeId)) {
                        diffType = 'modified';
                        indicator = '~';
                    }

                    lines.push({
                        lineNumber: lineNumber++,
                        content: content,
                        type: diffType,
                        indicator: indicator,
                        nodeId: node.nodeId
                    });

                    if (node.children) {
                        node.children.forEach(child => processNode(child, level + 1));
                    }
                };

                if (instance1.nodeTree) {
                    instance1.nodeTree.forEach(node => processNode(node));
                }
            }

            if (side === 'right') {
                // 处理右侧数据
                lineNumber = 1; // 重置行号
                const processNode = (node, level = 0) => {
                    const indent = '  '.repeat(level);
                    const content = `${indent}${node.nodeName} [${node.nodeType}]`;

                    // 检查节点是否有差异
                    let diffType = 'context';
                    let indicator = ' ';

                    if (differences.added && differences.added.some(a => a.nodeId === node.nodeId)) {
                        diffType = 'added';
                        indicator = '+';
                    } else if (differences.modified && differences.modified.some(m => m.nodeId === node.nodeId)) {
                        diffType = 'modified';
                        indicator = '~';
                    }

                    lines.push({
                        lineNumber: lineNumber++,
                        content: content,
                        type: diffType,
                        indicator: indicator,
                        nodeId: node.nodeId
                    });

                    if (node.children) {
                        node.children.forEach(child => processNode(child, level + 1));
                    }
                };

                if (instance2.nodeTree) {
                    instance2.nodeTree.forEach(node => processNode(node));
                }
            }

            // 如果只显示差异，过滤掉context行
            if (instanceCompareDialog.showOnlyDifferences) {
                return lines.filter(line => line.type !== 'context');
            }

            return lines;
        };

        // 获取差异行的CSS类
        const getDiffLineClass = (line) => {
            const classes = [];

            switch (line.type) {
                case 'added':
                    classes.push('diff-line-added');
                    break;
                case 'removed':
                    classes.push('diff-line-removed');
                    break;
                case 'modified':
                    classes.push('diff-line-modified');
                    break;
                case 'context':
                    classes.push('diff-line-context');
                    break;
                case 'separator':
                    classes.push('diff-line-separator');
                    break;
            }

            return classes.join(' ');
        };

        // 展开所有差异
        const expandAllDiffs = () => {
            ElMessage.info('展开所有差异');
        };

        // 折叠所有差异
        const collapseAllDiffs = () => {
            ElMessage.info('折叠所有差异');
        };

        // 提交实例
        const submitInstance = async () => {
            instanceDialog.loading = true;
            try {
                if (instanceDialog.isEdit) {
                    // 更新实例
                    await request('/api/v1/structure/instance/update_instance', {
                        method: 'POST',
                        body: JSON.stringify({
                            instanceId: instanceDialog.form.instanceId,
                            instanceName: instanceDialog.form.instanceName,
                            instanceDesc: instanceDialog.form.instanceDesc
                        })
                    });
                    ElMessage.success('更新成功');
                } else {
                    // 创建实例
                    await request('/api/v1/structure/instance/create_instance', {
                        method: 'POST',
                        body: JSON.stringify({
                            templateId: instanceDialog.form.templateId,
                            instanceCode: instanceDialog.form.instanceCode,
                            instanceName: instanceDialog.form.instanceName,
                            instanceDesc: instanceDialog.form.instanceDesc,
                            seriesId: instanceDialog.form.seriesId,
                            modelId: instanceDialog.form.modelId,
                            version: instanceDialog.form.instanceVersion,
                            creator: instanceDialog.form.creator
                        })
                    });
                    ElMessage.success('创建成功');
                }

                instanceDialog.visible = false;
                await queryInstances();
            } catch (error) {
                console.error('提交实例失败:', error);
                ElMessage.error('操作失败: ' + (error.message || '未知错误'));
            } finally {
                instanceDialog.loading = false;
            }
        };

        // 组件挂载时加载数据
        onMounted(async () => {
            // 若未登录（无用户名），跳转到登录页
            const name = (currentUser.value || '').trim();
            if (!name) {
                window.location.href = 'login.html';
                return;
            }
            loadDashboardData();

            // 添加全局点击事件，用于隐藏右键菜单
            document.addEventListener('click', (e) => {
                // 如果点击的不是右键菜单本身，则隐藏菜单
                if (!e.target.closest('#contextMenu')) {
                    hideContextMenu();
                }
            });

            // 添加右键事件监听
            document.addEventListener('contextmenu', (e) => {
                // 如果不是在树节点上右键，则隐藏菜单
                if (!e.target.closest('.el-tree-node')) {
                    hideContextMenu();
                }
            });

            // 添加ESC键监听，用于关闭右键菜单
            document.addEventListener('keydown', (e) => {
                if (e.key === 'Escape') {
                    hideContextMenu();
                }
            });
        });

        // 组件卸载时清理事件监听
        onUnmounted(() => {
            document.removeEventListener('click', hideContextMenu);
            document.removeEventListener('contextmenu', hideContextMenu);
            document.removeEventListener('keydown', hideContextMenu);
        });

        // 备件管理相关数据和方法
        const partSearch = reactive({
            keyword: '',
            status: ''
        });
        const parts = ref([]);
        const partLoading = ref(false);

        // 备件对话框
        const partDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            lockBizKey: null,
            sessionId: null,
            form: {
                id: null,
                partCode: '',
                partName: '',
                creator: currentUser,
                remark: '',
                status: 'ENABLED'
            },
            originalStatus: null, // 记录原始状态，用于比较是否变更
            rules: {
                partCode: [
                    { required: true, message: '请输入备件编码', trigger: 'blur' }
                ],
                partName: [
                    { required: true, message: '请输入备件名称', trigger: 'blur' }
                ],
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });

        // 备件详情对话框
const partDetailDialog = reactive({
    visible: false,
    data: null,
    workHourTree: [] // 工时树数据
});

        // 批量绑定工时对话框
        const batchBindDialog = reactive({
            visible: false,
            loading: false,
            form: {
                file: null,
                creator: currentUser
            },
            rules: {
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });

        // 上传模板对话框
        const uploadTemplateDialog = reactive({
            visible: false,
            loading: false,
            form: {
                file: null
            }
        });

        // 批量绑定结果对话框
        const batchBindResultDialog = reactive({
            visible: false,
            results: [],
            successCount: 0,
            failCount: 0
        });

        // 表单引用
        const partFormRef = ref(null);
        const batchBindFormRef = ref(null);
        const uploadTemplateFormRef = ref(null);
        const createFromTemplateFormRef = ref(null);

        // 刷新备件列表
        const refreshParts = async () => {
            partLoading.value = true;
            try {
                console.log('获取所有备件');
                const data = await request('/api/v1/part/list_parts');
                parts.value = data || [];
                console.log('获取备件列表成功，数量:', parts.value.length);
            } catch (error) {
                console.error('获取备件列表失败:', error);
                parts.value = [];
            } finally {
                partLoading.value = false;
            }
        };

        // 搜索备件
        const searchParts = async () => {
            partLoading.value = true;
            try {
                console.log('搜索备件，关键词:', partSearch.keyword, '状态:', partSearch.status);
                // 实际应该调用搜索API，这里暂时使用前端过滤模拟
                await refreshParts();
                
                if (partSearch.keyword || partSearch.status) {
                    const keyword = partSearch.keyword.toLowerCase();
                    parts.value = parts.value.filter(part => {
                        const matchKeyword = !keyword || 
                            part.partCode.toLowerCase().includes(keyword) || 
                            part.partName.toLowerCase().includes(keyword);
                            
                        const matchStatus = !partSearch.status || part.status === partSearch.status;
                        
                        return matchKeyword && matchStatus;
                    });
                }
            } catch (error) {
                console.error('搜索备件失败:', error);
                parts.value = [];
            } finally {
                partLoading.value = false;
            }
        };

        // 清空备件搜索条件
        const clearPartSearch = () => {
            partSearch.keyword = '';
            partSearch.status = '';
            refreshParts();
        };

        // 显示创建备件对话框
        const showCreatePartDialog = () => {
            partDialog.isEdit = false;
            partDialog.lockBizKey = null;
            partDialog.sessionId = null;
            partDialog.originalStatus = null;
            Object.assign(partDialog.form, {
                id: null,
                partCode: '',
                partName: '',
                creator: currentUser,
                remark: '',
                status: 'ENABLED'
            });
            partDialog.visible = true;
            
            // 重置表单验证状态
            if (partFormRef.value) {
                partFormRef.value.clearValidate();
            }
        };

        // 编辑备件
        const editPart = async (part) => {
            try {
                // 如果已持有锁（已编辑过），直接打开对话框
                if (permanentlyLockedParts.has(part.id)) {
                    partDialog.isEdit = true;
                    partDialog.lockBizKey = null;
                    partDialog.sessionId = null;
                    Object.assign(partDialog.form, {
                        id: part.id,
                        partCode: part.partCode,
                        partName: part.partName,
                        remark: part.remark,
                        status: part.status
                    });
                    partDialog.originalStatus = part.status; // 记录原始状态
                    partDialog.visible = true;
                    
                    // 重置表单验证状态
                    if (partFormRef.value) {
                        partFormRef.value.clearValidate();
                    }
                    return;
                }
                
                // 否则需要获取编辑锁
                const res = await acquireEditLock(part.id, 30, 'PART');
                if (!res || !res.success) {
                    ElMessageBox.alert(`该备件正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                    return;
                }

                partDialog.visible = true;
                partDialog.isEdit = true;
                partDialog.lockBizKey = part.id;
                partDialog.sessionId = res.sessionId;
                Object.assign(partDialog.form, {
                    id: part.id,
                    partCode: part.partCode,
                    partName: part.partName,
                    remark: part.remark,
                    status: part.status
                });
                partDialog.originalStatus = part.status; // 记录原始状态
                
                // 重置表单验证状态
                if (partFormRef.value) {
                    partFormRef.value.clearValidate();
                }
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };

        // 提交备件表单
        const submitPart = async () => {
            // 表单验证
            if (!partFormRef.value) {
                console.error('备件表单引用未找到');
                return;
            }
            
            try {
                await partFormRef.value.validate();
            } catch (error) {
                console.log('备件表单验证失败:', error);
                return;
            }
            
            partDialog.loading = true;
            
            try {
                if (partDialog.isEdit) {
                    // 更新备件
                    console.log('更新备件:', partDialog.form);
                    await request('/api/v1/part/update', {
                        method: 'POST',
                        body: JSON.stringify({
                            id: partDialog.form.id,
                            partName: partDialog.form.partName,
                            status: partDialog.form.status,
                            remark: partDialog.form.remark
                        })
                    });
                    ElMessage.success('备件更新成功');
                    
                    // 编辑模式：记录到持久锁定集合，后续不再释放锁
                    const bizKey = partDialog.form.id;
                    permanentlyLockedParts.add(bizKey);
                    console.log(`备件[${bizKey}]进入草稿锁定状态，后续不再释放锁`);
                    partKeepLockOnClose.value = true;
                    partDialog.lockBizKey = null;
                    partDialog.sessionId = null;
                } else {
                    // 创建备件
                    console.log('创建备件:', partDialog.form);
                    await request('/api/v1/part/create_part', {
                        method: 'POST',
                        body: JSON.stringify({
                            partCode: partDialog.form.partCode,
                            partName: partDialog.form.partName,
                            creator: partDialog.form.creator,
                            remark: partDialog.form.remark
                        })
                    });
                    ElMessage.success('备件创建成功');
                }
                
                // 关闭对话框
                partDialog.visible = false;
                
                // 刷新备件列表
                await refreshParts();
            } catch (error) {
                console.error('提交备件失败:', error);
                ElMessage.error('操作失败: ' + (error.message || '未知错误'));
            } finally {
                partDialog.loading = false;
            }
        };

        // 查看备件详情
const viewPartDetail = async (part) => {
    try {
        console.log('查看备件详情:', part.id);
        const response = await request(`/api/v1/part/get_part_detail?partId=${part.id}`);
        console.log('获取到的备件详情数据:', response);
        
        // 确保数据格式正确，处理API返回的数据结构
        let data = response.data || response;
        
        // 打印完整的数据结构，帮助调试
        console.log('完整的数据结构:', JSON.stringify(data));
        
        // 新的PartDetailVO结构包含partVO和workHourTreeVOList
        if (data && data.partVO) {
            // 设置备件详情数据
            partDetailDialog.data = data.partVO;
            
            // 设置工时树数据
            partDetailDialog.workHourTree = data.workHourTreeVOList || [];
            console.log('工时树数据:', partDetailDialog.workHourTree);
            
            // 处理工时树数据 - 直接使用WorkHourTreeVO结构
            if (partDetailDialog.workHourTree && partDetailDialog.workHourTree.length > 0) {
                console.log('原始工时树数据:', JSON.stringify(partDetailDialog.workHourTree));
                
                // 遍历每个工时树节点，确保数据结构完整
                partDetailDialog.workHourTree.forEach((item, index) => {
                    console.log(`工时树节点 ${index + 1}:`, item);
                    
                    // 确保workHourVO存在
                    if (!item.workHourVO) {
                        console.warn(`工时树节点 ${index + 1} 缺少workHourVO属性`);
                        item.workHourVO = {
                            id: item.id || 0,
                            code: item.code || 'UNKNOWN',
                            description: item.description || '未知工时',
                            standardHours: item.standardHours || 0,
                            type: item.type || 'UNKNOWN',
                            typeDescription: item.typeDescription || '未知类型'
                        };
                    } else {
                        console.log(`工时节点 ${index + 1} 的workHourVO:`, item.workHourVO);
                    }
                    
                    // 确保children是数组
                    if (item.children) {
                        if (!Array.isArray(item.children)) {
                            console.warn(`工时树节点 ${index + 1} 的children不是数组，进行转换`);
                            item.children = [item.children];
                        }
                        console.log(`工时节点 ${index + 1} 有 ${item.children.length} 个子工时`);
                        item.children.forEach((child, childIndex) => {
                            console.log(`子工时 ${childIndex + 1}:`, child);
                        });
                    } else {
                        console.log(`工时节点 ${index + 1} 没有子工时`);
                        item.children = [];
                    }
                });
                
                console.log('处理后的工时树数据:', partDetailDialog.workHourTree);
            }
        } else {
            // 如果数据不是预期的格式，尝试使用当前行数据填充
            console.warn('API返回的数据格式不正确，使用当前行数据');
            partDetailDialog.data = { ...part };
            partDetailDialog.workHourTree = [];
        }
        
        partDetailDialog.visible = true;
    } catch (error) {
        console.error('获取备件详情失败:', error);
        ElMessage.error('获取详情失败: ' + (error.message || '未知错误'));
    }
};

        // 切换备件状态（启用/禁用）
        const togglePartStatus = async (part) => {
            try {
                const action = part.status === 'ENABLED' ? '禁用' : '启用';
                const apiPath = part.status === 'ENABLED' ? '/api/v1/part/disable_part' : '/api/v1/part/enable_part';
                
                // 如果已经持有锁，可以直接操作；否则需要获取锁
                let needReleaseLock = false;
                if (!permanentlyLockedParts.has(part.id)) {
                    const res = await acquireEditLock(part.id, 30, 'PART');
                    if (!res || !res.success) {
                        ElMessageBox.alert(`该备件正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                        return;
                    }
                    needReleaseLock = true; // 标记需要释放锁
                }
                
                await ElMessageBox.confirm(
                    `确定要${action}备件"${part.partName}"吗？`,
                    `${action}确认`,
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );
                
                console.log(`${action}备件:`, part.id);
                await request(apiPath, {
                    method: 'POST',
                    body: JSON.stringify({ partId: part.id })
                });
                
                ElMessage.success(`${action}成功`);
                
                // 操作成功后，将此备件记录到持久锁定集合
                permanentlyLockedParts.add(part.id);
                console.log(`备件[${part.id}]进入草稿锁定状态，后续不再释放锁`);
                
                await refreshParts();
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('切换备件状态失败:', error);
                    ElMessage.error('操作失败: ' + (error.message || '未知错误'));
                    // 操作失败：如果是临时获取的锁则释放，已持有的锁保持
                    if (error !== 'cancel' && needReleaseLock) {
                        await releaseEditLock(part.id, 'PART');
                    }
                }
            }
        };

        // 删除备件
        const deletePart = async (part) => {
            try {
                // 如果已经持有锁，可以直接删除；否则需要获取锁
                let needReleaseLock = false;
                if (!permanentlyLockedParts.has(part.id)) {
                    const res = await acquireEditLock(part.id, 30, 'PART');
                    if (!res || !res.success) {
                        ElMessageBox.alert(`该备件正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                        return;
                    }
                    needReleaseLock = true; // 标记需要释放锁
                }
                
                await ElMessageBox.confirm(
                    `确定要删除备件"${part.partName}"吗？此操作不可恢复！`,
                    '删除确认',
                    {
                        confirmButtonText: '确定删除',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );
                
                console.log('删除备件:', part.id);
                await request('/api/v1/part/delete_part', {
                    method: 'POST',
                    body: JSON.stringify({ partId: part.id })
                });
                
                ElMessage.success('删除成功');
                
                // 删除成功后，从已编辑集合中移除并释放锁
                permanentlyLockedParts.delete(part.id);
                await releaseEditLock(part.id, 'PART');
                
                await refreshParts();
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('删除备件失败:', error);
                    ElMessage.error('删除失败: ' + (error.message || '未知错误'));
                    // 删除失败：如果是临时获取的锁则释放，已持有的锁保持
                    if (needReleaseLock) {
                        await releaseEditLock(part.id, 'PART');
                    }
                }
            }
        };

        // 显示批量绑定工时对话框
        const showBatchBindHoursDialog = () => {
            batchBindDialog.form = {
                file: null,
                creator: currentUser
            };
            batchBindDialog.visible = true;
            
            // 重置表单验证状态
            if (batchBindFormRef.value) {
                batchBindFormRef.value.clearValidate();
            }
        };

        // 处理批量绑定文件变化
        const handleBatchBindFileChange = (file) => {
            batchBindDialog.form.file = file.raw;
        };

        // 提交批量绑定
        const submitBatchBind = async () => {
            // 表单验证
            if (!batchBindFormRef.value) {
                console.error('批量绑定表单引用未找到');
                return;
            }
            
            try {
                await batchBindFormRef.value.validate();
            } catch (error) {
                console.log('批量绑定表单验证失败:', error);
                return;
            }
            
            if (!batchBindDialog.form.file) {
                ElMessage.error('请选择Excel文件');
                return;
            }
            
            batchBindDialog.loading = true;
            
            try {
                const formData = new FormData();
                formData.append('file', batchBindDialog.form.file);
                formData.append('creator', batchBindDialog.form.creator);
                
                const results = await request('/api/v1/part/batch_bind_hours', {
                    method: 'POST',
                    body: formData,
                    isFormData: true
                });
                
                // 计算成功和失败数量
                const successCount = results.filter(r => r.success).length;
                const failCount = results.length - successCount;
                
                // 显示结果对话框
                batchBindResultDialog.results = results;
                batchBindResultDialog.successCount = successCount;
                batchBindResultDialog.failCount = failCount;
                batchBindResultDialog.visible = true;
                
                // 关闭上传对话框
                batchBindDialog.visible = false;
            } catch (error) {
                console.error('批量绑定失败:', error);
                ElMessage.error('操作失败: ' + (error.message || '未知错误'));
            } finally {
                batchBindDialog.loading = false;
            }
        };

        // 下载工时模板
        const downloadPartHourTemplate = async () => {
            try {
                console.log('下载备件工时关联模板');
                
                // 使用fetch API获取文件并创建下载链接
                // 使用已定义的API_BASE作为基础URL
                const response = await fetch(`${API_BASE}/api/v1/part/download_template`, {
                    method: 'GET',
                    headers: {
                        'Accept': 'application/octet-stream',
                        'x-user-name': (() => { const u = (currentUser.value || '').trim(); if (!u) { window.location.href = 'login.html'; throw new Error('未登录，请先登录'); } return u; })(),
                        ...(currentSessionId.value ? { 'x-session-id': String(currentSessionId.value) } : {})
                    }
                });
                
                if (!response.ok) {
                    throw new Error(`下载失败: ${response.status} ${response.statusText}`);
                }
                
                // 获取文件名
                const contentDisposition = response.headers.get('content-disposition');
                let filename = '备件工时关联模板.xlsx';
                if (contentDisposition) {
                    const filenameMatch = contentDisposition.match(/filename\*=UTF-8''([^;]+)/i);
                    if (filenameMatch && filenameMatch[1]) {
                        filename = decodeURIComponent(filenameMatch[1]);
                    }
                }
                
                // 创建Blob并下载
                const blob = await response.blob();
                const url = window.URL.createObjectURL(blob);
                const a = document.createElement('a');
                a.href = url;
                a.download = filename;
                document.body.appendChild(a);
                a.click();
                window.URL.revokeObjectURL(url);
                document.body.removeChild(a);
                
                console.log('模板下载成功');
                ElMessage.success('模板下载成功');
            } catch (error) {
                console.error('下载模板失败:', error);
                ElMessage.error('下载失败: ' + (error.message || '未知错误'));
            }
        };

        // 显示上传模板对话框
        const showUploadTemplateDialog = () => {
            uploadTemplateDialog.form = {
                file: null
            };
            uploadTemplateDialog.visible = true;
        };

        // 处理模板文件变化
        const handleTemplateFileChange = (file) => {
            uploadTemplateDialog.form.file = file.raw;
        };

        // 提交上传模板
        const submitUploadTemplate = async () => {
            if (!uploadTemplateDialog.form.file) {
                ElMessage.error('请选择模板文件');
                return;
            }
            
            uploadTemplateDialog.loading = true;
            
            try {
                const formData = new FormData();
                formData.append('file', uploadTemplateDialog.form.file);
                
                await request('/api/v1/part/upload_template', {
                    method: 'POST',
                    body: formData,
                    isFormData: true
                });
                
                uploadTemplateDialog.visible = false;
                ElMessage.success('模板上传成功');
            } catch (error) {
                console.error('上传模板失败:', error);
                ElMessage.error('上传失败: ' + (error.message || '未知错误'));
            } finally {
                uploadTemplateDialog.loading = false;
            }
        };

        // 解绑工时
        const unbindHour = async (partId, hourId) => {
            try {
                await ElMessageBox.confirm(
                    '确定要解绑此工时吗？',
                    '解绑确认',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );
                
                console.log('解绑工时:', partId, hourId);
                await request('/api/v1/part/unbind_hour', {
                    method: 'POST',
                    body: JSON.stringify({ partId, hourId })
                });
                
                ElMessage.success('解绑成功');
                
                // 更新详情对话框中的工时列表
                if (partDetailDialog.visible && partDetailDialog.data && partDetailDialog.data.id === partId) {
                    partDetailDialog.hours = partDetailDialog.hours.filter(h => h.id !== hourId);
                }
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('解绑工时失败:', error);
                    ElMessage.error('解绑失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // ==================== 工时管理 ====================
        // 工时搜索条件
        const workHourSearch = reactive({
            keyword: '',
            type: '',
            status: '',
            usageId: '', // 新增：可按用法ID筛选
            partId: '' // 新增：可按备件ID筛选
        });

        // 工时列表数据
        const workHours = ref([]);
        const workHourLoading = ref(false);
        const expandedWorkHours = ref([]); // 当前展开的行IDs，空数组表示没有行被展开
        const subWorkHours = reactive({}); // 子工时数据，以父工时ID为键
        const subWorkHourLoading = reactive({}); // 子工时加载状态，以父工时ID为键

        // 创建/编辑主工时对话框
        const mainWorkHourDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            form: {
                code: '',
                description: '',
                type: 'MAIN',
                creator: ''
            },
            rules: {
                code: [
                    { required: true, message: '请输入工时编码', trigger: 'blur' }
                ],
                description: [
                    { required: true, message: '请输入工时描述', trigger: 'blur' }
                ],
                type: [
                    { required: true, message: '请选择工时类型', trigger: 'change' }
                ],
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });

        // 创建/编辑子工时对话框
        const subWorkHourDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            parentId: null,
            parentWorkHourName: '',
            form: {
                parentId: null,
                code: '',
                description: '',
                standardHours: 1,
                type: 'SUB',
                stepOrder: 1,
                creator: ''
            },
            rules: {
                code: [
                    { required: true, message: '请输入工时编码', trigger: 'blur' }
                ],
                description: [
                    { required: true, message: '请输入工时描述', trigger: 'blur' }
                ],
                standardHours: [
                    { required: true, message: '请输入标准工时', trigger: 'blur' }
                ],
                type: [
                    { required: true, message: '请选择工时类型', trigger: 'change' }
                ],
                stepOrder: [
                    { required: true, message: '请输入步骤顺序', trigger: 'blur' }
                ],
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });

        // 工时详情对话框
        const workHourDetailDialog = reactive({
            visible: false,
            data: null,
            children: []
        });

        // 批量上传子工时对话框
        const batchUploadSubDialog = reactive({
            visible: false,
            loading: false,
            parentId: null,
            parentWorkHourName: '',
            form: {
                parentId: null,
                file: null,
                creator: ''
            },
            rules: {
                file: [
                    { required: true, message: '请选择Excel文件', trigger: 'change' }
                ],
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });

        // 批量上传结果对话框
        const batchUploadResultDialog = reactive({
            visible: false,
            results: [],
            successCount: 0,
            failCount: 0
        });

        // 上传工时模板对话框
        const uploadWorkHourTemplateDialog = reactive({
            visible: false,
            loading: false,
            form: {
                file: null
            }
        });

        // 从模板创建工时对话框
        const createFromTemplateDialog = reactive({
            visible: false,
            loading: false,
            selectedTemplate: null,
            availableTemplates: [],
            templateLoading: false,
            // 主工时模板分页
            mainTemplatePagination: {
                pageNo: 1,
                pageSize: 10,
                total: 0
            },
            mainTemplateSearch: {
                codeKeyword: '',
                description: ''
            },
            // 子工时模板相关
            subTemplates: [],
            subTemplateLoading: false,
            subTemplatePagination: {
                pageNo: 1,
                pageSize: 10,
                total: 0
            },
            subTemplateSearch: {
                codeKeyword: '',
                description: ''
            },
            form: {
                mainCode: '',
                mainDescription: '',
                mainType: 'MAIN',
                usageId: null,
                partId: null,
                creator: '',
                subWorkHours: []
            },
            rules: {
                mainCode: [
                    { required: true, message: '请输入主工时代码', trigger: 'blur' }
                ],
                usageId: [
                    { required: true, message: '请输入用法ID', trigger: 'blur' }
                ],
                partId: [
                    { required: true, message: '请输入备件ID', trigger: 'blur' }
                ],
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });

        // 工时模板相关数据
        const workHourFormats = ref([]);
        const workHourFormatLoading = ref(false);
        const workHourFormatSearch = reactive({
            codeKeyword: '',
            description: '',
            type: '',
            status: ''
        });
        const workHourFormatPagination = reactive({
            pageNo: 1,
            pageSize: 10,
            total: 0
        });

        // 记录已进入草稿锁定状态的工时模板ID（持久锁定，提交审核前不释放）
        const permanentlyLockedWorkHourFormats = new Set();

        // 工时模板对话框
        const workHourFormatDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            lockBizKey: null,
            sessionId: null,
            form: {
                code: '',
                description: '',
                type: '',
                status: 'ENABLED',
                creator: ''
            },
            rules: {
                code: [
                    { required: true, message: '请输入工时代码', trigger: 'blur' }
                ],
                type: [
                    { required: true, message: '请选择工时类型', trigger: 'change' }
                ],
                creator: [
                    { required: true, message: '请输入创建人', trigger: 'blur' }
                ]
            }
        });

        // 工时模板批量上传结果对话框
        const workHourFormatBatchResultDialog = reactive({
            visible: false,
            results: [],
            successCount: 0,
            failCount: 0
        });

        // 工时模板草稿对话框
        const workHourFormatDraftDialog = reactive({
            visible: false,
            loading: false,
            created: [],
            updated: [],
            deleted: [],
            // 分页信息
            pagination: {
                pageNo: 1,
                pageSize: 10,
                total: 0,
                totalPages: 0
            }
        });

        // 工时模板对比对话框
        const workHourFormatCompareDialog = reactive({
            visible: false,
            loading: false,
            original: null,
            draft: null
        });

        // 刷新工时列表
        const workHourPager = reactive({ pageNo: 1, pageSize: 10, total: 0, totalPages: 0 });
        const refreshWorkHours = async () => {
            try {
                workHourLoading.value = true;
                // 重置展开状态
                expandedWorkHours.value = [];
                const payload = {
                    pageNo: workHourPager.pageNo,
                    pageSize: workHourPager.pageSize,
                    codeKeyword: (workHourSearch.keyword || '').trim() || undefined,
                    status: (workHourSearch.status || '').trim() || undefined,
                    usageId: (() => { const v = String(workHourSearch.usageId || '').trim(); return v ? Number(v) : undefined; })()
                };
                const resp = await request('/api/v1/workhour/query_main', {
                    method: 'POST',
                    body: JSON.stringify(payload)
                });
                const data = resp || {};
                workHours.value = Array.isArray(data.workHours) ? data.workHours : [];
                workHourPager.total = Number(data.total || 0);
                workHourPager.totalPages = Number(data.totalPages || 0);
                workHourPager.pageNo = Number(data.pageNo || workHourPager.pageNo);
                workHourPager.pageSize = Number(data.pageSize || workHourPager.pageSize);
                console.log('获取工时列表成功，数量:', workHours.value.length, '总数:', workHourPager.total);
            } catch (error) {
                console.error('获取工时列表失败:', error);
                ElMessage.error('获取工时列表失败: ' + (error.message || '未知错误'));
                workHours.value = [];
                workHourPager.total = 0;
                workHourPager.totalPages = 0;
            } finally {
                workHourLoading.value = false;
            }
        };

        // 搜索工时
        const searchWorkHours = () => {
            workHourPager.pageNo = 1; // 搜索重置到第一页
            console.log('搜索工时:', workHourSearch);
            refreshWorkHours();
        };

        // 清空工时搜索条件
        const clearWorkHourSearch = () => {
            workHourSearch.keyword = '';
            workHourSearch.type = '';
            workHourSearch.status = '';
            workHourSearch.usageId = '';
            workHourSearch.partId = '';
            workHourPager.pageNo = 1;
            refreshWorkHours();
        };

        // 根据备件ID查询工时树
        const queryWorkHoursByPartId = async () => {
            const partId = (workHourSearch.partId || '').trim();
            if (!partId) {
                ElMessage.warning('请输入备件ID');
                return;
            }
            const partIdNum = Number(partId);
            if (isNaN(partIdNum) || partIdNum <= 0) {
                ElMessage.warning('备件ID必须是大于0的数字');
                return;
            }
            try {
                workHourLoading.value = true;
                // 重置展开状态
                expandedWorkHours.value = [];
                const resp = await request(`/api/v1/workhour/query_by_part?partId=${partIdNum}`);
                const data = resp || [];
                // 将工时树列表转换为扁平列表（只显示主工时，子工时通过展开显示）
                workHours.value = Array.isArray(data) ? data.map(tree => {
                    // 提取主工时VO
                    const mainWorkHour = tree.workHourVO || tree;
                    // 保存子工时数据到subWorkHours中，以便展开时显示
                    if (tree.children && Array.isArray(tree.children) && tree.children.length > 0) {
                        subWorkHours[mainWorkHour.id] = tree.children;
                    }
                    return mainWorkHour;
                }).filter(Boolean) : [];
                workHourPager.total = workHours.value.length;
                workHourPager.totalPages = 1;
                workHourPager.pageNo = 1;
                workHourPager.pageSize = workHours.value.length || 10;
                ElMessage.success(`查询成功，找到 ${workHours.value.length} 个主工时`);
            } catch (error) {
                console.error('根据备件ID查询工时失败:', error);
                ElMessage.error('根据备件ID查询工时失败: ' + (error.message || '未知错误'));
                workHours.value = [];
                workHourPager.total = 0;
                workHourPager.totalPages = 0;
            } finally {
                workHourLoading.value = false;
            }
        };

        // 从用法入口跳转到工时并带入 usageId
        const goToWorkHoursForUsage = (usageRow) => {
            activeMenu.value = 'workhour';
            workHourSearch.usageId = usageRow?.id ?? '';
            workHourPager.pageNo = 1;
            refreshWorkHours();
        };

        // 车型入口 - 进入备件/工时管理（可在此按需加载实例或上下文）
        const enterPartFromModel = (modelRow) => {
            activeMenu.value = 'part';
            // 可在此预加载与车型相关的实例/用法上下文（如需）
            refreshParts();
        };
        const enterWorkhourFromModel = (modelRow) => {
            activeMenu.value = 'workhour';
            workHourSearch.usageId = '';
            workHourPager.pageNo = 1;
            refreshWorkHours();
        };

        // 处理工时展开事件
        const handleWorkHourExpand = async (row, expanded) => {
            console.log('展开/收起事件:', row.id, expanded);
            
            // 始终重置expandedWorkHours数组
            if (expanded) {
                // 如果是展开，则设置为当前行ID
                expandedWorkHours.value = [row.id];
                // 加载子工时数据
                await loadSubWorkHours(row.id);
            } else {
                // 如果是收起，则清空数组
                expandedWorkHours.value = [];
            }
            
            console.log('当前展开的行:', expandedWorkHours.value);
        };

        // 加载子工时
        const loadSubWorkHours = async (parentId, forceRefresh = false) => {
            try {
                // 如果已经有数据且不强制刷新，则直接返回
                if (!forceRefresh && subWorkHours[parentId] && subWorkHours[parentId].length > 0) {
                    console.log(`使用缓存的子工时数据，父工时ID: ${parentId}`);
                    return;
                }
                
                subWorkHourLoading[parentId] = true;
                const response = await request(`/api/v1/workhour/query_sub?parentId=${parentId}`);
                subWorkHours[parentId] = response || [];
                console.log(`获取子工时成功，父工时ID: ${parentId}, 数量:`, subWorkHours[parentId].length);
            } catch (error) {
                console.error(`获取子工时失败，父工时ID: ${parentId}:`, error);
                ElMessage.error('获取子工时失败: ' + (error.message || '未知错误'));
                subWorkHours[parentId] = [];
            } finally {
                subWorkHourLoading[parentId] = false;
            }
        };

        // 分配会话（当本地没有sessionId时）
        const ensureSessionId = async () => {
            let sid = (currentSessionId.value || (() => { try { return localStorage.getItem('sessionId'); } catch { return null; } })());
            if (sid) return Number(sid);
            const allocated = await request('/api/v1/lock/allocate_session', { method: 'POST' });
            if (!allocated) throw new Error('分配会话失败');
            currentSessionId.value = allocated;
            try { localStorage.setItem('sessionId', String(allocated)); } catch {}
            return Number(allocated);
        };

        // 显示创建主工时对话框（无会话则先分配）
        const showCreateMainWorkHourDialog = async () => {
            const storedSidRaw = (mainWorkHourDialog.sessionId ?? currentSessionId.value ?? (() => { try { return localStorage.getItem('sessionId'); } catch { return null; } })());
            const parsedSid = Number(storedSidRaw);
            const useSid = (Number.isFinite(parsedSid) && parsedSid > 0) ? parsedSid : await ensureSessionId();
            mainWorkHourDialog.sessionId = useSid;
            mainWorkHourDialog.isEdit = false;
            mainWorkHourDialog.form = {
                code: '',
                description: '',
                type: 'MAIN',
                creator: currentUser.value
            };
            mainWorkHourDialog.visible = true;
        };

        // 显示从模板创建工时对话框
        const showCreateFromTemplateDialog = async () => {
            createFromTemplateDialog.visible = true;
            createFromTemplateDialog.selectedTemplate = null;
            createFromTemplateDialog.form = {
                mainCode: '',
                mainDescription: '',
                mainType: 'MAIN',
                usageId: workHourSearch.usageId ? Number(workHourSearch.usageId) : null,
                partId: null,
                creator: currentUser.value || '',
                subWorkHours: [{
                    code: '',
                    description: '',
                    standardHours: 0,
                    stepOrder: 1
                }]
            };
            // 重置搜索和分页
            createFromTemplateDialog.mainTemplateSearch = { codeKeyword: '', description: '' };
            createFromTemplateDialog.mainTemplatePagination = { pageNo: 1, pageSize: 10, total: 0 };
            createFromTemplateDialog.subTemplateSearch = { codeKeyword: '', description: '' };
            createFromTemplateDialog.subTemplatePagination = { pageNo: 1, pageSize: 10, total: 0 };
            // 加载可用主工时模板列表
            await loadAvailableWorkHourTemplates();
            // 加载子工时模板列表
            await loadSubWorkHourTemplates();
        };

        // 加载可用主工时模板列表（分页查询）
        const loadAvailableWorkHourTemplates = async () => {
            try {
                createFromTemplateDialog.templateLoading = true;
                const payload = {
                    pageNo: createFromTemplateDialog.mainTemplatePagination.pageNo,
                    pageSize: createFromTemplateDialog.mainTemplatePagination.pageSize,
                    status: 'ENABLED',
                    type: 'MAIN',  // 只查询主工时类型的模板
                    codeKeyword: createFromTemplateDialog.mainTemplateSearch.codeKeyword || undefined,
                    description: createFromTemplateDialog.mainTemplateSearch.description || undefined
                };
                const resp = await request('/api/v1/workhour-format/query_page', {
                    method: 'POST',
                    body: JSON.stringify(payload)
                });
                createFromTemplateDialog.availableTemplates = resp.records || [];
                createFromTemplateDialog.mainTemplatePagination.total = resp.total || 0;
                console.log('加载主工时模板列表成功，数量:', createFromTemplateDialog.availableTemplates.length);
            } catch (error) {
                console.error('加载主工时模板列表失败:', error);
                ElMessage.error('加载主工时模板列表失败: ' + (error.message || '未知错误'));
                createFromTemplateDialog.availableTemplates = [];
                createFromTemplateDialog.mainTemplatePagination.total = 0;
            } finally {
                createFromTemplateDialog.templateLoading = false;
            }
        };

        // 搜索主工时模板
        const searchMainTemplates = () => {
            createFromTemplateDialog.mainTemplatePagination.pageNo = 1;
            loadAvailableWorkHourTemplates();
        };

        // 主工时模板分页变化
        const handleMainTemplatePageChange = (pageNo) => {
            createFromTemplateDialog.mainTemplatePagination.pageNo = pageNo;
            loadAvailableWorkHourTemplates();
        };

        const handleMainTemplateSizeChange = (pageSize) => {
            createFromTemplateDialog.mainTemplatePagination.pageSize = pageSize;
            createFromTemplateDialog.mainTemplatePagination.pageNo = 1;
            loadAvailableWorkHourTemplates();
        };

        // 加载子工时模板列表（分页查询）
        const loadSubWorkHourTemplates = async () => {
            try {
                createFromTemplateDialog.subTemplateLoading = true;
                const payload = {
                    pageNo: createFromTemplateDialog.subTemplatePagination.pageNo,
                    pageSize: createFromTemplateDialog.subTemplatePagination.pageSize,
                    status: 'ENABLED',
                    type: 'SUB',  // 只查询子工时类型的模板
                    codeKeyword: createFromTemplateDialog.subTemplateSearch.codeKeyword || undefined,
                    description: createFromTemplateDialog.subTemplateSearch.description || undefined
                };
                const resp = await request('/api/v1/workhour-format/query_page', {
                    method: 'POST',
                    body: JSON.stringify(payload)
                });
                createFromTemplateDialog.subTemplates = resp.records || [];
                createFromTemplateDialog.subTemplatePagination.total = resp.total || 0;
                console.log('加载子工时模板列表成功，数量:', createFromTemplateDialog.subTemplates.length);
            } catch (error) {
                console.error('加载子工时模板列表失败:', error);
                ElMessage.error('加载子工时模板列表失败: ' + (error.message || '未知错误'));
                createFromTemplateDialog.subTemplates = [];
                createFromTemplateDialog.subTemplatePagination.total = 0;
            } finally {
                createFromTemplateDialog.subTemplateLoading = false;
            }
        };

        // 搜索子工时模板
        const searchSubTemplates = () => {
            createFromTemplateDialog.subTemplatePagination.pageNo = 1;
            loadSubWorkHourTemplates();
        };

        // 子工时模板分页变化
        const handleSubTemplatePageChange = (pageNo) => {
            createFromTemplateDialog.subTemplatePagination.pageNo = pageNo;
            loadSubWorkHourTemplates();
        };

        const handleSubTemplateSizeChange = (pageSize) => {
            createFromTemplateDialog.subTemplatePagination.pageSize = pageSize;
            createFromTemplateDialog.subTemplatePagination.pageNo = 1;
            loadSubWorkHourTemplates();
        };

        // 从子工时模板添加到子工时列表
        const addSubWorkHourFromTemplate = (template) => {
            const nextStepOrder = createFromTemplateDialog.form.subWorkHours.length > 0
                ? Math.max(...createFromTemplateDialog.form.subWorkHours.map(s => s.stepOrder || 0)) + 1
                : 1;
            createFromTemplateDialog.form.subWorkHours.push({
                code: template.code || '',
                description: template.description || '',
                standardHours: 0,  // 需要用户手动输入
                stepOrder: nextStepOrder
            });
            ElMessage.success('已添加子工时模板');
        };

        // 选择模板
        const onTemplateSelected = (template) => {
            if (!template) {
                createFromTemplateDialog.form.mainCode = '';
                createFromTemplateDialog.form.mainDescription = '';
                createFromTemplateDialog.form.subWorkHours = [];
                return;
            }
            createFromTemplateDialog.selectedTemplate = template;
            createFromTemplateDialog.form.mainCode = template.code || '';
            createFromTemplateDialog.form.mainDescription = template.description || '';
            // 注意：模板不包含子工时信息，需要用户手动输入
            // 如果模板有子工时信息，可以在这里加载
            if (createFromTemplateDialog.form.subWorkHours.length === 0) {
                // 初始化一个空的子工时，用户可以添加更多
                createFromTemplateDialog.form.subWorkHours = [{
                    code: '',
                    description: '',
                    standardHours: 0,
                    stepOrder: 1
                }];
            }
        };

        // 添加子工时行
        const addSubWorkHourRow = () => {
            const nextStepOrder = createFromTemplateDialog.form.subWorkHours.length > 0
                ? Math.max(...createFromTemplateDialog.form.subWorkHours.map(s => s.stepOrder || 0)) + 1
                : 1;
            createFromTemplateDialog.form.subWorkHours.push({
                code: '',
                description: '',
                standardHours: 0,
                stepOrder: nextStepOrder
            });
        };

        // 删除子工时行
        const removeSubWorkHourRow = (index) => {
            createFromTemplateDialog.form.subWorkHours.splice(index, 1);
            // 重新排序stepOrder
            createFromTemplateDialog.form.subWorkHours.forEach((item, idx) => {
                item.stepOrder = idx + 1;
            });
        };

        // 提交从模板创建工时
        const submitCreateFromTemplate = async () => {
            try {
                // 验证
                if (!createFromTemplateDialog.form.mainCode) {
                    ElMessage.error('请输入主工时代码');
                    return;
                }
                if (!createFromTemplateDialog.form.usageId) {
                    ElMessage.error('请输入用法ID');
                    return;
                }
                if (!createFromTemplateDialog.form.partId) {
                    ElMessage.error('请输入备件ID');
                    return;
                }
                if (!createFromTemplateDialog.form.creator) {
                    ElMessage.error('请输入创建人');
                    return;
                }
                if (!createFromTemplateDialog.form.subWorkHours || createFromTemplateDialog.form.subWorkHours.length === 0) {
                    ElMessage.error('至少需要添加一个子工时');
                    return;
                }
                // 验证子工时数据
                for (let i = 0; i < createFromTemplateDialog.form.subWorkHours.length; i++) {
                    const sub = createFromTemplateDialog.form.subWorkHours[i];
                    if (!sub.code) {
                        ElMessage.error(`第${i + 1}个子工时的编码不能为空`);
                        return;
                    }
                    if (!sub.standardHours || sub.standardHours <= 0) {
                        ElMessage.error(`第${i + 1}个子工时的标准工时必须大于0`);
                        return;
                    }
                    if (!sub.stepOrder || sub.stepOrder <= 0) {
                        ElMessage.error(`第${i + 1}个子工时的步骤顺序必须大于0`);
                        return;
                    }
                }

                createFromTemplateDialog.loading = true;
                const payload = {
                    mainCode: createFromTemplateDialog.form.mainCode,
                    mainDescription: createFromTemplateDialog.form.mainDescription || '',
                    mainType: 'MAIN',
                    usageId: createFromTemplateDialog.form.usageId,
                    partId: createFromTemplateDialog.form.partId,
                    creator: createFromTemplateDialog.form.creator,
                    subWorkHours: createFromTemplateDialog.form.subWorkHours.map(sub => ({
                        code: sub.code,
                        description: sub.description || '',
                        standardHours: Number(sub.standardHours),
                        stepOrder: Number(sub.stepOrder)
                    }))
                };

                const response = await request('/api/v1/workhour/create_from_template', {
                    method: 'POST',
                    body: JSON.stringify(payload)
                });

                ElMessage.success('从模板创建工时树成功');
                createFromTemplateDialog.visible = false;
                await refreshWorkHours();
            } catch (error) {
                console.error('从模板创建工时失败:', error);
                ElMessage.error('创建失败: ' + (error.message || '未知错误'));
            } finally {
                createFromTemplateDialog.loading = false;
            }
        };

        // 显示创建子工时对话框（进入前预占父记录）
        const showCreateSubWorkHourDialog = async (parentWorkHour) => {
            subWorkHourDialog.isEdit = false;
            subWorkHourDialog.parentId = parentWorkHour.id;
            subWorkHourDialog.parentWorkHourName = `${parentWorkHour.code} - ${parentWorkHour.description}`;
            subWorkHourDialog.form = {
                parentId: parentWorkHour.id,
                code: '',
                description: '',
                standardHours: 1,
                type: 'SUB',
                stepOrder: 1,
                creator: currentUser.value
            };
            try {
                const res = await acquireEditLock(parentWorkHour.id);
                if (!res || !res.success) {
                    ElMessageBox.alert(`当前父工时正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                    return;
                }
                subWorkHourDialog.lockBizKey = parentWorkHour.id;
                subWorkHourDialog.sessionId = null;
                subWorkHourDialog.visible = true;
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };

        // 提交主工时（不释放锁，锁随会话）
        const submitMainWorkHour = async () => {
            try {
                mainWorkHourDialog.loading = true;
                if (mainWorkHourDialog.isEdit) {
                    const requestData = {
                        workHourId: mainWorkHourDialog.form.id,
                        code: mainWorkHourDialog.form.code,
                        description: mainWorkHourDialog.form.description,
                        stepOrder: null
                    };
                    await request('/api/v1/workhour/update', {
                        method: 'POST',
                        body: JSON.stringify(requestData),
                        headers: undefined
                    });
                    ElMessage.success('已保存（草稿）');
                } else {
                    await request('/api/v1/workhour/create_main', {
                        method: 'POST',
                        body: JSON.stringify({
                            ...mainWorkHourDialog.form
                        })
                    });
                    ElMessage.success('已创建（草稿）');
                }
                // 保存后关闭弹窗，但不释放锁（由 onClose 判断）
                mainKeepLockOnClose.value = true;
                mainWorkHourDialog.visible = false;
                await refreshWorkHours();
            } catch (error) {
                console.error('提交工时失败:', error);
                ElMessage.error('提交失败: ' + (error.message || '未知错误'));
            } finally {
                mainWorkHourDialog.loading = false;
            }
        };

        // 提交子工时（不释放锁，锁随会话）
        const submitSubWorkHour = async () => {
            try {
                subWorkHourDialog.loading = true;
                if (subWorkHourDialog.isEdit) {
                    const requestData = {
                        workHourId: subWorkHourDialog.form.id,
                        code: subWorkHourDialog.form.code,
                        description: subWorkHourDialog.form.description,
                        standardHours: subWorkHourDialog.form.standardHours,
                        stepOrder: subWorkHourDialog.form.stepOrder
                    };
                    await request('/api/v1/workhour/update', {
                        method: 'POST',
                        body: JSON.stringify(requestData),
                        headers: undefined
                    });
                    ElMessage.success('已保存（草稿）');
                } else {
                    await request('/api/v1/workhour/create_sub', {
                        method: 'POST',
                        body: JSON.stringify({
                            ...subWorkHourDialog.form
                        }),
                        headers: undefined
                    });
                    ElMessage.success('已创建（草稿）');
                }
                // 保存后关闭弹窗，但不释放锁（由 onClose 判断）
                subKeepLockOnClose.value = true;
                subWorkHourDialog.visible = false;
                await loadSubWorkHours(subWorkHourDialog.parentId, true);
            } catch (error) {
                console.error('提交工时失败:', error);
                ElMessage.error('提交失败: ' + (error.message || '未知错误'));
            } finally {
                subWorkHourDialog.loading = false;
            }
        };

        // 编辑工时（先预占，成功才打开弹窗）
        const editWorkHour = async (workHour) => {
            try {
                const res = await acquireEditLock(workHour.id);
                if (!res || !res.success) {
                    ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                    return;
                }
                if (workHour.isMainWorkHour) {
                    mainWorkHourDialog.isEdit = true;
                    mainWorkHourDialog.form = {
                        id: workHour.id,
                        code: workHour.code,
                        description: workHour.description,
                        type: workHour.type
                    };
                    mainWorkHourDialog.lockBizKey = workHour.id;
                    mainWorkHourDialog.sessionId = null;
                    mainWorkHourDialog.visible = true;
                } else {
                    subWorkHourDialog.isEdit = true;
                    subWorkHourDialog.parentId = workHour.parentId;
                    subWorkHourDialog.form = {
                        id: workHour.id,
                        parentId: workHour.parentId,
                        code: workHour.code,
                        description: workHour.description,
                        standardHours: workHour.standardHours,
                        type: workHour.type,
                        stepOrder: workHour.stepOrder
                    };
                    subWorkHourDialog.lockBizKey = workHour.id;
                    subWorkHourDialog.sessionId = null;
                    subWorkHourDialog.visible = true;
                }
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };

        // 查看工时详情
        const viewWorkHourDetail = async (workHour) => {
            try {
                console.log('查看工时详情:', workHour.id);
                // 改为使用请求体，默认合并草稿
                const response = await request('/api/v1/workhour/detail', {
                    method: 'POST',
                    body: JSON.stringify({ workHourId: workHour.id, isDraft: true })
                });
                workHourDetailDialog.data = response;
                workHourDetailDialog.children = [];
                if (workHour.isMainWorkHour) {
                    try {
                        const subResponse = await request(`/api/v1/workhour/query_sub?parentId=${workHour.id}`);
                        workHourDetailDialog.children = subResponse || [];
                    } catch (error) {
                        console.error('获取子工时失败:', error);
                        workHourDetailDialog.children = [];
                    }
                }
                workHourDetailDialog.visible = true;
            } catch (error) {
                console.error('获取工时详情失败:', error);
                ElMessage.error('获取详情失败: ' + (error.message || '未知错误'));
            }
        };

        // 统一的详情查询（支持是否合并草稿）
        const fetchWorkHourDetail = async (workHourId, isDraft = true) => {
            return await request('/api/v1/workhour/detail', {
                method: 'POST',
                body: JSON.stringify({ workHourId, isDraft })
            });
        };

        // 草稿 vs 原数据对话框
        const workHourCompareDialog = reactive({
            visible: false,
            loading: false,
            original: null,
            draft: null
        });

        const compareDraftWithOriginal = async (draftRow) => {
            try {
                const workHourId = draftRow?.workHourVO?.id;
                if (!workHourId) {
                    ElMessage.warning('草稿缺少工时ID，无法对比');
                    return;
                }
                workHourCompareDialog.loading = true;
                // 原始数据（不合并草稿）
                const original = await fetchWorkHourDetail(workHourId, false);
                workHourCompareDialog.original = original || null;
                workHourCompareDialog.draft = draftRow.workHourVO || null;
                workHourCompareDialog.visible = true;
            } catch (e) {
                console.error('对比原数据失败:', e);
                ElMessage.error(e?.message || '对比原数据失败');
            } finally {
                workHourCompareDialog.loading = false;
            }
        };

        // 带锁的确认操作：确认后执行，不释放锁；取消则释放锁
        const confirmWithLock = async (workHour, confirmText, onConfirmed) => {
            try {
                const res = await acquireEditLock(workHour.id);
                if (!res || !res.success) {
                    ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                    return false;
                }
                await ElMessageBox.confirm(confirmText, '确认操作', {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    type: 'warning'
                });
                await onConfirmed();
                return true;
            } catch (e) {
                if (e !== 'cancel') {
                    console.error('操作失败:', e);
                    ElMessage.error(e?.message || '操作失败');
                } else {
                    // 用户取消：释放锁
                    try { await releaseEditLock(workHour.id); } catch {}
                }
                return false;
            }
        };

        // 切换工时状态（改为先获取锁，再确认，确认后执行；不释放锁）
        const toggleWorkHourStatus = async (workHour) => {
            const action = workHour.status === 'ENABLED' ? '禁用' : '启用';
            const ok = await confirmWithLock(workHour, `确定要${action}该工时吗？`, async () => {
                const url = workHour.status === 'ENABLED' ?
                    `/api/v1/workhour/disable?workHourId=${workHour.id}` :
                    `/api/v1/workhour/enable?workHourId=${workHour.id}`;
                await request(url, { method: 'POST' });
                // 立即刷新视图
                if (workHour.isMainWorkHour) {
                    await refreshWorkHours();
                } else if (workHour.parentId) {
                    delete subWorkHours[workHour.parentId];
                    await loadSubWorkHours(workHour.parentId, true);
                }
                ElMessage.success(`${action}成功`);
            });
            return ok;
        };

        // 删除工时（改为先获取锁，再确认，确认后执行；不释放锁）
        const deleteWorkHour = async (workHour) => {
            const ok = await confirmWithLock(workHour, '确定要删除该工时吗？', async () => {
                await request(`/api/v1/workhour/delete?workHourId=${workHour.id}`, { method: 'POST' });
                ElMessage.success('删除成功');
                if (workHour.isMainWorkHour) {
                    await refreshWorkHours();
                } else if (workHour.parentId) {
                    delete subWorkHours[workHour.parentId];
                    await loadSubWorkHours(workHour.parentId);
                }
            });
            return ok;
        };

        // 显示批量上传子工时对话框
        const showBatchUploadSubWorkHoursDialog = (parentWorkHour) => {
            batchUploadSubDialog.parentId = parentWorkHour.id;
            batchUploadSubDialog.parentWorkHourName = `${parentWorkHour.code} - ${parentWorkHour.description}`;
            batchUploadSubDialog.form = {
                parentId: parentWorkHour.id,
                file: null,
                creator: currentUser.value
            };
            batchUploadSubDialog.visible = true;
        };

        // 处理批量上传文件变化
        const handleBatchUploadFileChange = (file) => {
            batchUploadSubDialog.form.file = file.raw;
        };

        // 提交批量上传子工时
        const submitBatchUploadSub = async () => {
            if (!batchUploadSubDialog.form.file) {
                ElMessage.error('请选择Excel文件');
                return;
            }
            
            if (!batchUploadSubDialog.form.creator) {
                ElMessage.error('请输入创建人');
                return;
            }
            
            batchUploadSubDialog.loading = true;
            
            try {
                const formData = new FormData();
                formData.append('file', batchUploadSubDialog.form.file);
                formData.append('parentId', batchUploadSubDialog.form.parentId);
                formData.append('creator', batchUploadSubDialog.form.creator);
                
                const response = await request('/api/v1/workhour/batch_upload_sub', {
                    method: 'POST',
                    body: formData,
                    isFormData: true
                });
                
                // 处理结果
                const results = response || [];
                const successCount = results.filter(item => item.success).length;
                const failCount = results.length - successCount;
                
                batchUploadResultDialog.results = results;
                batchUploadResultDialog.successCount = successCount;
                batchUploadResultDialog.failCount = failCount;
                batchUploadResultDialog.visible = true;
                
                batchUploadSubDialog.visible = false;
                
                // 刷新子工时列表
                if (successCount > 0) {
                    await loadSubWorkHours(batchUploadSubDialog.form.parentId);
                }
            } catch (error) {
                console.error('批量上传子工时失败:', error);
                ElMessage.error('上传失败: ' + (error.message || '未知错误'));
            } finally {
                batchUploadSubDialog.loading = false;
            }
        };

        // 下载工时模板
        const downloadWorkHourTemplate = async () => {
            try {
                console.log('下载工时批量上传模板');
                
                // 使用fetch API获取文件并创建下载链接
                const response = await fetch(`${API_BASE}/api/v1/workhour/download_template`, {
                    method: 'GET',
                    headers: {
                        'Accept': 'application/octet-stream',
                        'x-user-name': (() => { const u = (currentUser.value || '').trim(); if (!u) { window.location.href = 'login.html'; throw new Error('未登录，请先登录'); } return u; })(),
                        ...(() => { const sid = (currentSessionId.value || (() => { try { return localStorage.getItem('sessionId'); } catch { return null; } })()); return sid ? { 'x-session-id': String(sid) } : {}; })()
                    }
                });
                
                if (!response.ok) {
                    throw new Error(`下载失败: ${response.status} ${response.statusText}`);
                }
                
                // 获取文件名
                const contentDisposition = response.headers.get('content-disposition');
                let filename = '工时批量上传模板.xlsx';
                if (contentDisposition) {
                    const filenameMatch = contentDisposition.match(/filename\*=UTF-8''([^;]+)/i);
                    if (filenameMatch && filenameMatch[1]) {
                        filename = decodeURIComponent(filenameMatch[1]);
                    }
                }
                
                // 创建Blob并下载
                const blob = await response.blob();
                const url = window.URL.createObjectURL(blob);
                const a = document.createElement('a');
                a.href = url;
                a.download = filename;
                document.body.appendChild(a);
                a.click();
                window.URL.revokeObjectURL(url);
                document.body.removeChild(a);
                
                console.log('模板下载成功');
                ElMessage.success('模板下载成功');
            } catch (error) {
                console.error('下载模板失败:', error);
                ElMessage.error('下载失败: ' + (error.message || '未知错误'));
            }
        };

        // 显示上传工时模板对话框
        const showUploadWorkHourTemplateDialog = () => {
            uploadWorkHourTemplateDialog.form = {
                file: null
            };
            uploadWorkHourTemplateDialog.visible = true;
        };

        // 处理工时模板文件变化
        const handleWorkHourTemplateFileChange = (file) => {
            uploadWorkHourTemplateDialog.form.file = file.raw;
        };

        // 提交上传工时模板
        const submitUploadWorkHourTemplate = async () => {
            if (!uploadWorkHourTemplateDialog.form.file) {
                ElMessage.error('请选择模板文件');
                return;
            }
            
            uploadWorkHourTemplateDialog.loading = true;
            
            try {
                const formData = new FormData();
                formData.append('file', uploadWorkHourTemplateDialog.form.file);
                
                await request('/api/v1/workhour/upload_template', {
                    method: 'POST',
                    body: formData,
                    isFormData: true
                });
                
                uploadWorkHourTemplateDialog.visible = false;
                ElMessage.success('模板上传成功');
            } catch (error) {
                console.error('上传模板失败:', error);
                ElMessage.error('上传失败: ' + (error.message || '未知错误'));
            } finally {
                uploadWorkHourTemplateDialog.loading = false;
            }
        };

        // ================ 工时模板管理 ================
        
        // 刷新工时模板列表
        const refreshWorkHourFormats = async () => {
            try {
                workHourFormatLoading.value = true;
                const payload = {
                    codeKeyword: workHourFormatSearch.codeKeyword || undefined,
                    description: workHourFormatSearch.description || undefined,
                    type: workHourFormatSearch.type || undefined,
                    status: workHourFormatSearch.status || undefined,
                    pageNo: workHourFormatPagination.pageNo,
                    pageSize: workHourFormatPagination.pageSize
                };
                const resp = await request('/api/v1/workhour-format/query_page', {
                    method: 'POST',
                    body: JSON.stringify(payload)
                });
                workHourFormats.value = resp.records || [];
                workHourFormatPagination.total = resp.total || 0;
                console.log('获取工时模板列表成功，数量:', workHourFormats.value.length);
            } catch (error) {
                console.error('获取工时模板列表失败:', error);
                ElMessage.error('获取工时模板列表失败: ' + (error.message || '未知错误'));
                workHourFormats.value = [];
                workHourFormatPagination.total = 0;
            } finally {
                workHourFormatLoading.value = false;
            }
        };

        // 搜索工时模板
        const searchWorkHourFormats = () => {
            workHourFormatPagination.pageNo = 1;
            refreshWorkHourFormats();
        };

        // 清空搜索条件
        const clearWorkHourFormatSearch = () => {
            workHourFormatSearch.codeKeyword = '';
            workHourFormatSearch.description = '';
            workHourFormatSearch.type = '';
            workHourFormatSearch.status = '';
            searchWorkHourFormats();
        };

        // 分页变化处理
        const handleWorkHourFormatPageChange = (pageNo) => {
            workHourFormatPagination.pageNo = pageNo;
            refreshWorkHourFormats();
        };

        const handleWorkHourFormatSizeChange = (pageSize) => {
            workHourFormatPagination.pageSize = pageSize;
            workHourFormatPagination.pageNo = 1;
            refreshWorkHourFormats();
        };

        // 显示创建工时模板对话框
        const showCreateWorkHourFormatDialog = () => {
            workHourFormatDialog.isEdit = false;
            workHourFormatDialog.form = {
                code: '',
                description: '',
                type: '',
                creator: currentUser.value || ''
            };
            workHourFormatDialog.visible = true;
        };

        // 显示编辑工时模板对话框
        const showEditWorkHourFormatDialog = async (row) => {
            try {
                // 先获取编辑锁
                const res = await acquireEditLock(row.id, 30, 'WORK_HOUR_FORMAT');
                if (!res || !res.success) {
                    ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                    return;
                }
                
                workHourFormatDialog.isEdit = true;
                workHourFormatDialog.form = {
                    id: row.id,
                    code: row.code,
                    description: row.description,
                    type: row.type,
                    status: row.status,
                    creator: row.creator
                };
                workHourFormatDialog.lockBizKey = row.id;
                workHourFormatDialog.sessionId = res.sessionId;
                workHourFormatDialog.visible = true;
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };

        // 对话框关闭时释放锁
        const onWorkHourFormatDialogClosed = async () => {
            const bizKey = workHourFormatDialog.lockBizKey;
            
            // 如果这条数据已经进入草稿锁定状态，不释放锁
            if (bizKey && permanentlyLockedWorkHourFormats.has(bizKey)) {
                console.log(`工时模板[${bizKey}]已进入草稿锁定状态，不释放锁`);
                workHourFormatDialog.lockBizKey = null;
                workHourFormatDialog.sessionId = null;
                return;
            }
            
            // 否则正常释放锁（用户取消或未提交）
            if (bizKey) {
                console.log(`工时模板[${bizKey}]未提交，释放锁`);
                await releaseEditLock(bizKey, 'WORK_HOUR_FORMAT');
                workHourFormatDialog.lockBizKey = null;
                workHourFormatDialog.sessionId = null;
            }
        };

        // 提交工时模板（创建/更新）
        const submitWorkHourFormat = async () => {
            try {
                workHourFormatDialog.loading = true;
                
                if (workHourFormatDialog.isEdit) {
                    // 更新
                    await request('/api/v1/workhour-format/update', {
                        method: 'POST',
                        body: JSON.stringify({
                            workHourFormatId: workHourFormatDialog.form.id,
                            code: workHourFormatDialog.form.code,
                            description: workHourFormatDialog.form.description,
                            type: workHourFormatDialog.form.type,
                            status: workHourFormatDialog.form.status
                        })
                    });
                    ElMessage.success('更新成功，数据已保存为草稿，提交审核前将保持锁定');
                } else {
                    // 创建
                    await request('/api/v1/workhour-format/create', {
                        method: 'POST',
                        body: JSON.stringify({
                            code: workHourFormatDialog.form.code,
                            description: workHourFormatDialog.form.description,
                            type: workHourFormatDialog.form.type,
                            creator: workHourFormatDialog.form.creator
                        })
                    });
                    ElMessage.success('创建成功');
                }
                
                // 提交成功后清空锁信息，不释放锁（草稿状态下保持锁定）
                // 只有在编辑模式下才保持锁，创建模式下不需要锁
                if (workHourFormatDialog.isEdit) {
                    // 编辑模式：记录到持久锁定集合，后续不再释放锁
                    const bizKey = workHourFormatDialog.form.id;
                    permanentlyLockedWorkHourFormats.add(bizKey);
                    console.log(`工时模板[${bizKey}]进入草稿锁定状态，后续不再释放锁`);
                    workHourFormatDialog.lockBizKey = null;
                    workHourFormatDialog.sessionId = null;
                }
                
                workHourFormatDialog.visible = false;
                refreshWorkHourFormats();
            } catch (error) {
                console.error('操作失败:', error);
                ElMessage.error('操作失败: ' + (error.message || '未知错误'));
            } finally {
                workHourFormatDialog.loading = false;
            }
        };

        // 启用工时模板（需要编辑锁）
        const enableWorkHourFormat = async (row) => {
            try {
                // 1. 先获取编辑锁
                const lockResult = await acquireEditLock(row.id, 30, 'WORK_HOUR_FORMAT');
                
                if (!lockResult || !lockResult.success) {
                    // 锁获取失败，提示被占用
                    const lockHolder = lockResult?.lockedHolderDisplayName || lockResult?.lockHolder || '其他用户';
                    const expireTime = lockResult?.expireTime || '-';
                    ElMessageBox.alert(
                        `该工时模板正在被 ${lockHolder} 编辑中，预计释放时间：${expireTime}`,
                        '无法操作',
                        { type: 'warning' }
                    );
                    return;
                }
                
                // 2. 获取锁成功，询问用户确认
                await ElMessageBox.confirm(
                    '确定要启用该工时模板吗？操作后数据将保存为草稿，提交审核前将保持锁定。',
                    '确认启用',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );
                
                // 3. 执行启用操作
                await request(`/api/v1/workhour-format/enable?workHourFormatId=${row.id}`, {
                    method: 'POST'
                });
                
                // 4. 操作成功，记录到持久锁定集合，不释放锁（数据进入草稿状态）
                permanentlyLockedWorkHourFormats.add(row.id);
                console.log(`工时模板[${row.id}]启用成功，进入草稿锁定状态`);
                ElMessage.success('启用成功，数据已保存为草稿，提交审核前将保持锁定');
                refreshWorkHourFormats();
                
            } catch (error) {
                // 操作失败或取消，检查是否需要释放锁
                // 如果这条数据已经在草稿锁定状态，不释放锁
                if (!permanentlyLockedWorkHourFormats.has(row.id)) {
                    try {
                        await releaseEditLock(row.id, 'WORK_HOUR_FORMAT');
                        console.log(`工时模板[${row.id}]操作取消/失败，释放锁`);
                    } catch (e) {
                        console.error('释放锁失败:', e);
                    }
                } else {
                    console.log(`工时模板[${row.id}]已在草稿锁定状态，不释放锁`);
                }
                
                if (error !== 'cancel') {
                    console.error('启用失败:', error);
                    ElMessage.error('启用失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 禁用工时模板（需要编辑锁）
        const disableWorkHourFormat = async (row) => {
            try {
                // 1. 先获取编辑锁
                const lockResult = await acquireEditLock(row.id, 30, 'WORK_HOUR_FORMAT');
                
                if (!lockResult || !lockResult.success) {
                    // 锁获取失败，提示被占用
                    const lockHolder = lockResult?.lockedHolderDisplayName || lockResult?.lockHolder || '其他用户';
                    const expireTime = lockResult?.expireTime || '-';
                    ElMessageBox.alert(
                        `该工时模板正在被 ${lockHolder} 编辑中，预计释放时间：${expireTime}`,
                        '无法操作',
                        { type: 'warning' }
                    );
                    return;
                }
                
                // 2. 获取锁成功，询问用户确认
                await ElMessageBox.confirm(
                    '确定要禁用该工时模板吗？操作后数据将保存为草稿，提交审核前将保持锁定。',
                    '确认禁用',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }
                );
                
                // 3. 执行禁用操作
                await request(`/api/v1/workhour-format/disable?workHourFormatId=${row.id}`, {
                    method: 'POST'
                });
                
                // 4. 操作成功，记录到持久锁定集合，不释放锁（数据进入草稿状态）
                permanentlyLockedWorkHourFormats.add(row.id);
                console.log(`工时模板[${row.id}]禁用成功，进入草稿锁定状态`);
                ElMessage.success('禁用成功，数据已保存为草稿，提交审核前将保持锁定');
                refreshWorkHourFormats();
                
            } catch (error) {
                // 操作失败或取消，检查是否需要释放锁
                // 如果这条数据已经在草稿锁定状态，不释放锁
                if (!permanentlyLockedWorkHourFormats.has(row.id)) {
                    try {
                        await releaseEditLock(row.id, 'WORK_HOUR_FORMAT');
                        console.log(`工时模板[${row.id}]操作取消/失败，释放锁`);
                    } catch (e) {
                        console.error('释放锁失败:', e);
                    }
                } else {
                    console.log(`工时模板[${row.id}]已在草稿锁定状态，不释放锁`);
                }
                
                if (error !== 'cancel') {
                    console.error('禁用失败:', error);
                    ElMessage.error('禁用失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 删除工时模板（需要编辑锁）
        const deleteWorkHourFormat = async (row) => {
            try {
                // 1. 先获取编辑锁
                const lockResult = await acquireEditLock(row.id, 30, 'WORK_HOUR_FORMAT');
                
                if (!lockResult || !lockResult.success) {
                    // 锁获取失败，提示被占用
                    const lockHolder = lockResult?.lockedHolderDisplayName || lockResult?.lockHolder || '其他用户';
                    const expireTime = lockResult?.expireTime || '-';
                    ElMessageBox.alert(
                        `该工时模板正在被 ${lockHolder} 编辑中，预计释放时间：${expireTime}`,
                        '无法操作',
                        { type: 'warning' }
                    );
                    return;
                }
                
                // 2. 获取锁成功，询问用户确认
                await ElMessageBox.confirm(
                    '确定要删除该工时模板吗？操作后数据将保存为草稿，提交审核前将保持锁定。',
                    '确认删除',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'error'
                    }
                );
                
                // 3. 执行删除操作
                await request(`/api/v1/workhour-format/delete?workHourFormatId=${row.id}`, {
                    method: 'POST'
                });
                
                // 4. 操作成功，记录到持久锁定集合，不释放锁（数据进入草稿状态）
                permanentlyLockedWorkHourFormats.add(row.id);
                console.log(`工时模板[${row.id}]删除成功，进入草稿锁定状态`);
                ElMessage.success('删除成功，数据已保存为草稿，提交审核前将保持锁定');
                refreshWorkHourFormats();
                
            } catch (error) {
                // 操作失败或取消，检查是否需要释放锁
                // 如果这条数据已经在草稿锁定状态，不释放锁
                if (!permanentlyLockedWorkHourFormats.has(row.id)) {
                    try {
                        await releaseEditLock(row.id, 'WORK_HOUR_FORMAT');
                        console.log(`工时模板[${row.id}]操作取消/失败，释放锁`);
                    } catch (e) {
                        console.error('释放锁失败:', e);
                    }
                } else {
                    console.log(`工时模板[${row.id}]已在草稿锁定状态，不释放锁`);
                }
                
                if (error !== 'cancel') {
                    console.error('删除失败:', error);
                    ElMessage.error('删除失败: ' + (error.message || '未知错误'));
                }
            }
        };

        // 工时模板表格行样式
        const getWorkHourFormatRowClassName = ({ row }) => {
            if (row.status === 'DELETED') {
                return 'deleted-row';
            }
            return '';
        };

        // 下载工时模板Excel模板
        const downloadWorkHourFormatTemplate = async () => {
            try {
                const response = await fetch(apiBaseUrl + '/api/v1/workhour-format/download_template');
                if (!response.ok) {
                    throw new Error('下载失败');
                }
                const blob = await response.blob();
                const url = window.URL.createObjectURL(blob);
                const a = document.createElement('a');
                a.href = url;
                a.download = '工时模板批量上传模板.xlsx';
                document.body.appendChild(a);
                a.click();
                document.body.removeChild(a);
                window.URL.revokeObjectURL(url);
                ElMessage.success('下载成功');
            } catch (error) {
                console.error('下载模板失败:', error);
                ElMessage.error('下载失败: ' + (error.message || '未知错误'));
            }
        };

        // 处理批量上传成功
        const handleWorkHourFormatBatchUploadSuccess = (response) => {
            if (response.code === '0000' && response.data) {
                const results = response.data;
                workHourFormatBatchResultDialog.results = results;
                workHourFormatBatchResultDialog.successCount = results.filter(r => r.success).length;
                workHourFormatBatchResultDialog.failCount = results.filter(r => !r.success).length;
                workHourFormatBatchResultDialog.visible = true;
                
                ElMessage.success(`导入完成！成功: ${workHourFormatBatchResultDialog.successCount} 条，失败: ${workHourFormatBatchResultDialog.failCount} 条`);
                refreshWorkHourFormats();
            } else {
                ElMessage.error('导入失败: ' + (response.info || '未知错误'));
            }
        };

        // 处理批量上传失败
        const handleWorkHourFormatBatchUploadError = (error) => {
            console.error('批量上传失败:', error);
            ElMessage.error('上传失败: ' + (error.message || '未知错误'));
        };

        // 处理上传模板文件成功
        const handleWorkHourFormatTemplateUploadSuccess = (response) => {
            if (response.code === '0000') {
                ElMessage.success('模板文件上传成功！');
            } else {
                ElMessage.error('上传失败: ' + (response.info || '未知错误'));
            }
        };

        // 处理上传模板文件失败
        const handleWorkHourFormatTemplateUploadError = (error) => {
            console.error('上传模板文件失败:', error);
            ElMessage.error('上传失败: ' + (error.message || '未知错误'));
        };

        // 打开工时模板草稿对话框
        const openWorkHourFormatDraftDialog = async (opType = 'CREATE', pageNo = 1, pageSize = 10) => {
            try {
                workHourFormatDraftDialog.loading = true;
                const data = await request('/api/v1/workhour-format/query_draft', {
                    method: 'POST',
                    body: JSON.stringify({
                        opType: opType,
                        pageNo: pageNo,
                        pageSize: pageSize
                    })
                });
                
                // 更新分页信息
                workHourFormatDraftDialog.pagination.pageNo = data.pageNo || 1;
                workHourFormatDraftDialog.pagination.pageSize = data.pageSize || 10;
                workHourFormatDraftDialog.pagination.total = data.total || 0;
                workHourFormatDraftDialog.pagination.totalPages = data.totalPages || 0;
                
                // 根据操作类型更新对应的数据
                if (opType === 'CREATE') {
                    workHourFormatDraftDialog.created = Array.isArray(data?.workHourFormatDrafts) ? data.workHourFormatDrafts : [];
                } else if (opType === 'UPDATE') {
                    workHourFormatDraftDialog.updated = Array.isArray(data?.workHourFormatDrafts) ? data.workHourFormatDrafts : [];
                } else if (opType === 'DELETE') {
                    workHourFormatDraftDialog.deleted = Array.isArray(data?.workHourFormatDrafts) ? data.workHourFormatDrafts : [];
                }
                
                workHourFormatDraftDialog.visible = true;
            } catch (e) {
                console.error('查询工时模板草稿失败:', e);
                ElMessage.error(e?.message || '查询草稿失败');
            } finally {
                workHourFormatDraftDialog.loading = false;
            }
        };

        // 删除工时模板草稿
        const handleDeleteWorkHourFormatDraft = async (row) => {
            try {
                let draftId = row?.id ?? row?.draftId;
                if (draftId == null) {
                    ElMessage.error('草稿ID不存在');
                    return;
                }
                
                await ElMessageBox.confirm('确定要删除该草稿吗？', '提示', {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    type: 'warning'
                });
                
                await request(`/api/v1/lock/delete_draft?draftId=${draftId}`, {
                    method: 'POST'
                });
                
                ElMessage.success('删除草稿成功');
                // 重新加载当前页草稿
                openWorkHourFormatDraftDialog('CREATE', workHourFormatDraftDialog.pagination.pageNo, workHourFormatDraftDialog.pagination.pageSize);
            } catch (error) {
                if (error !== 'cancel') {
                    console.error('删除草稿失败:', error);
                    ElMessage.error(error?.message || '删除草稿失败');
                }
            }
        };

        // 对比工时模板草稿与原数据
        const compareWorkHourFormatDraftWithOriginal = async (row) => {
            try {
                workHourFormatCompareDialog.loading = true;
                workHourFormatCompareDialog.visible = true;
                
                const draftData = row?.workHourFormatVO;
                workHourFormatCompareDialog.draft = draftData;
                
                // 如果有原始ID，查询原始数据（不合并草稿）
                if (draftData?.id) {
                    try {
                        const originalData = await request('/api/v1/workhour-format/detail', {
                            method: 'POST',
                            body: JSON.stringify({
                                workHourFormatId: draftData.id,
                                isDraft: false  // 不合并草稿，查询原始数据
                            })
                        });
                        workHourFormatCompareDialog.original = originalData;
                    } catch (e) {
                        console.warn('查询原数据失败（可能已删除）:', e);
                        workHourFormatCompareDialog.original = null;
                    }
                } else {
                    workHourFormatCompareDialog.original = null;
                }
            } catch (e) {
                console.error('对比失败:', e);
                ElMessage.error(e?.message || '对比失败');
            } finally {
                workHourFormatCompareDialog.loading = false;
            }
        };

        // ======== 编辑预占锁：获取 / 释放 ========
		const acquireEditLock = async (bizKey, ttlMinutes = 30, bizType = 'WORK_HOUR') => {
			const res = await request('/api/v1/lock/acquire_edit_lock', {
				method: 'POST',
				body: JSON.stringify({ bizKey, ttl: ttlMinutes, bizType })
			});
			if (res && res.sessionId) {
				currentSessionId.value = res.sessionId;
				try { localStorage.setItem('sessionId', String(res.sessionId)); } catch {}
			}
			return res;
		};

		// 统一格式化锁持有者
		const formatLockHolder = (res) => {
			const displayName = res && res.lockedHolderDisplayName;
			const username = res && res.lockHolder;
			if (displayName && username) return `${displayName}（${username}）`;
			return displayName || username || '他人';
		};

		// 设置 scopeId（用于区分不同车型和业务类型的草稿）
		const setScopeId = (modelId, bizType) => {
			if (modelId) {
				// 如果有车型ID，格式为: modelId_BizType
				currentScopeId.value = `${modelId}_${bizType}`;
			} else {
				// 如果没有车型ID（通用业务），直接使用业务类型
				currentScopeId.value = bizType;
			}
		};

		const releaseEditLock = async (bizKey, bizType = 'WORK_HOUR') => {
			try {
				await request(`/api/v1/lock/release_edit_lock?bizKey=${bizKey}&bizType=${bizType}`, { method: 'POST' });
			} catch (e) {
				console.warn('释放编辑锁失败(忽略):', e);
			}
		};

        // 对话框关闭时释放锁
        const onMainDialogClosed = async () => {
            if (mainKeepLockOnClose.value) {
                // 保存关闭：不释放锁，仅重置标志
                mainKeepLockOnClose.value = false;
                return;
            }
            if (mainWorkHourDialog.lockBizKey) {
                await releaseEditLock(mainWorkHourDialog.lockBizKey);
                mainWorkHourDialog.lockBizKey = null;
                mainWorkHourDialog.sessionId = null;
            }
        };
        const onSubDialogClosed = async () => {
            if (subKeepLockOnClose.value) {
                subKeepLockOnClose.value = false;
                return;
            }
            if (subWorkHourDialog.lockBizKey) {
                await releaseEditLock(subWorkHourDialog.lockBizKey);
                subWorkHourDialog.lockBizKey = null;
                subWorkHourDialog.sessionId = null;
            }
        };
        
        // 配置类别对话框关闭时释放锁
        const onCategoryDialogClosed = async () => {
            if (categoryKeepLockOnClose.value) {
                // 保存关闭：不释放锁，仅重置标志
                categoryKeepLockOnClose.value = false;
                return;
            }
            
            // 如果是已编辑过的记录，永不释放锁（由后端超时处理）
            if (categoryDialog.lockBizKey && editedCategories.value.has(categoryDialog.lockBizKey)) {
                console.log('已编辑记录，保持锁定状态:', categoryDialog.lockBizKey);
                return;
            }
            
            // 仅在获取锁后未提交就关闭的情况下释放锁
            if (categoryDialog.lockBizKey) {
                await releaseEditLock(categoryDialog.lockBizKey, 'CONFIG_CATEGORY');
                categoryDialog.lockBizKey = null;
                categoryDialog.sessionId = null;
            }
        };
        
        // 备件对话框关闭时释放锁
        const onPartDialogClosed = async () => {
            if (partKeepLockOnClose.value) {
                // 保存关闭：不释放锁，仅重置标志
                partKeepLockOnClose.value = false;
                return;
            }
            
            // 如果是已编辑过的记录，永不释放锁（由后端超时处理）
            if (partDialog.lockBizKey && permanentlyLockedParts.has(partDialog.lockBizKey)) {
                console.log('已编辑备件记录，保持锁定状态:', partDialog.lockBizKey);
                return;
            }
            
            // 仅在获取锁后未提交就关闭的情况下释放锁
            if (partDialog.lockBizKey) {
                await releaseEditLock(partDialog.lockBizKey, 'PART');
                partDialog.lockBizKey = null;
                partDialog.sessionId = null;
            }
        };
        
        // 配置项对话框关闭时释放锁
        const onItemDialogClosed = async () => {
            if (itemKeepLockOnClose.value) {
                // 保存关闭：不释放锁，仅重置标志
                itemKeepLockOnClose.value = false;
                return;
            }
            
            // 如果是已编辑过的记录，永不释放锁（由后端超时处理）
            if (itemDialog.lockBizKey && editedItems.value.has(itemDialog.lockBizKey)) {
                console.log('已编辑记录，保持锁定状态:', itemDialog.lockBizKey);
                return;
            }
            
            // 仅在获取锁后未提交就关闭的情况下释放锁
            if (itemDialog.lockBizKey) {
                await releaseEditLock(itemDialog.lockBizKey, 'CONFIG_ITEM');
                itemDialog.lockBizKey = null;
                itemDialog.sessionId = null;
            }
        };
        
        // 系统大类对话框关闭时释放锁
        const onSysCategoryDialogClosed = async () => {
            if (sysCategoryKeepLockOnClose.value) {
                // 保存关闭：不释放锁，仅重置标志
                sysCategoryKeepLockOnClose.value = false;
                return;
            }
            
            // 如果是已编辑过的记录，永不释放锁（由后端超时处理）
            if (sysCategoryDialog.lockBizKey && editedSysCategories.value.has(sysCategoryDialog.lockBizKey)) {
                console.log('已编辑记录，保持锁定状态:', sysCategoryDialog.lockBizKey);
                return;
            }
            
            // 仅在获取锁后未提交就关闭的情况下释放锁
            if (sysCategoryDialog.lockBizKey) {
                await releaseEditLock(sysCategoryDialog.lockBizKey, 'SYSTEM_CATEGORY');
                sysCategoryDialog.lockBizKey = null;
                sysCategoryDialog.sessionId = null;
            }
        };
        
        // 系统分组对话框关闭时释放锁
        const onSysGroupDialogClosed = async () => {
            if (sysGroupKeepLockOnClose.value) {
                // 保存关闭：不释放锁，仅重置标志
                sysGroupKeepLockOnClose.value = false;
                return;
            }
            
            // 如果是已编辑过的记录，永不释放锁（由后端超时处理）
            if (sysGroupDialog.lockBizKey && editedSysGroups.value.has(sysGroupDialog.lockBizKey)) {
                console.log('已编辑记录，保持锁定状态:', sysGroupDialog.lockBizKey);
                return;
            }
            
            // 仅在获取锁后未提交就关闭的情况下释放锁
            if (sysGroupDialog.lockBizKey) {
                await releaseEditLock(sysGroupDialog.lockBizKey, 'SYSTEM_GROUP');
                sysGroupDialog.lockBizKey = null;
                sysGroupDialog.sessionId = null;
            }
        };

        // 页面关闭时兜底释放（仅释放未编辑过的锁）
        onMounted(() => {
            window.addEventListener('beforeunload', () => {
                if (mainWorkHourDialog.lockBizKey) {
                    releaseEditLock(mainWorkHourDialog.lockBizKey);
                }
                if (subWorkHourDialog.lockBizKey) {
                    releaseEditLock(subWorkHourDialog.lockBizKey);
                }
                // 配置类别和配置项的锁不在这里释放
                // 一旦编辑过，锁由后端超时机制处理
                // 如果未编辑就关闭页面，锁会由后端超时释放
            });
        });

        const draftDialog = reactive({
            visible: false,
            loading: false,
            created: [],
            updated: [],
            deleted: [],
            // 分页信息
            pagination: {
                pageNo: 1,
                pageSize: 10,
                total: 0,
                totalPages: 0
            }
        });

        const openDraftDialog = async (opType = 'CREATE', pageNo = 1, pageSize = 10) => {
            try {
                draftDialog.loading = true;
                const data = await request('/api/v1/workhour/query_draft', {
                    method: 'POST',
                    body: JSON.stringify({
                        opType: opType,
                        pageNo: pageNo,
                        pageSize: pageSize
                    })
                });
                
                // 更新分页信息
                draftDialog.pagination.pageNo = data.pageNo || 1;
                draftDialog.pagination.pageSize = data.pageSize || 10;
                draftDialog.pagination.total = data.total || 0;
                draftDialog.pagination.totalPages = data.totalPages || 0;
                
                // 根据操作类型更新对应的数据
                if (opType === 'CREATE') {
                    draftDialog.created = Array.isArray(data?.workHourDrafts) ? data.workHourDrafts : [];
                } else if (opType === 'UPDATE') {
                    draftDialog.updated = Array.isArray(data?.workHourDrafts) ? data.workHourDrafts : [];
                } else if (opType === 'DELETE') {
                    draftDialog.deleted = Array.isArray(data?.workHourDrafts) ? data.workHourDrafts : [];
                }
                
                draftDialog.visible = true;
            } catch (e) {
                console.error('查询草稿失败:', e);
                ElMessage.error(e?.message || '查询草稿失败');
            } finally {
                draftDialog.loading = false;
            }
        };

        const deleteDraftBySeq = async (seqNo) => {
            if (seqNo == null || Number.isNaN(Number(seqNo))) {
                throw new Error('无效的草稿序号');
            }
            return await request(`/api/v1/lock/delete_draft?seqNo=${encodeURIComponent(seqNo)}`, {
                method: 'POST'
            });
        };

        const handleDeleteDraft = async (row) => {
            try {
                // 新版以 draftId 删除；草稿查询返回 WorkHourDraftVO{id, workHourVO}
                let draftId = row?.id ?? row?.draftId;
                if (draftId == null) {
                    const { value } = await ElMessageBox.prompt('请输入要删除的草稿ID（draftId）', '删除草稿', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        inputPattern: /^\d+$/,
                        inputErrorMessage: '请输入数字ID'
                    });
                    draftId = Number(value);
                }
                await ElMessageBox.confirm('确认删除该条草稿吗？', '确认删除', {
                    confirmButtonText: '删除',
                    cancelButtonText: '取消',
                    type: 'warning'
                });
                const ok = await request(`/api/v1/lock/delete_draft?draftId=${encodeURIComponent(draftId)}`, { method: 'POST' });
                if (ok) {
                    ElMessage.success('删除草稿成功');
                    // 重新加载当前页草稿
                    await openDraftDialog('CREATE', draftDialog.pagination.pageNo, draftDialog.pagination.pageSize);
                } else {
                    ElMessage.warning('草稿可能未删除');
                }
            } catch (e) {
                if (e !== 'cancel') {
                    console.error('删除草稿失败:', e);
                    ElMessage.error(e?.message || '删除草稿失败');
                }
            }
        };

        // 工时草稿分页处理函数
        const handleDraftPageChange = (pageNo, opType = 'CREATE') => {
            draftDialog.pagination.pageNo = pageNo;
            openDraftDialog(opType, pageNo, draftDialog.pagination.pageSize);
        };

        const handleDraftSizeChange = (pageSize, opType = 'CREATE') => {
            draftDialog.pagination.pageSize = pageSize;
            draftDialog.pagination.pageNo = 1;
            openDraftDialog(opType, 1, pageSize);
        };

        // 工时模板草稿分页处理函数
        const handleWorkHourFormatDraftPageChange = (pageNo, opType = 'CREATE') => {
            workHourFormatDraftDialog.pagination.pageNo = pageNo;
            openWorkHourFormatDraftDialog(opType, pageNo, workHourFormatDraftDialog.pagination.pageSize);
        };

        const handleWorkHourFormatDraftSizeChange = (pageSize, opType = 'CREATE') => {
            workHourFormatDraftDialog.pagination.pageSize = pageSize;
            workHourFormatDraftDialog.pagination.pageNo = 1;
            openWorkHourFormatDraftDialog(opType, 1, pageSize);
        };

        // 工时草稿标签页切换处理
        const handleDraftTabChange = (tabName) => {
            // 重置分页到第一页
            draftDialog.pagination.pageNo = 1;
            // 根据标签页名称加载对应数据
            openDraftDialog(tabName, 1, draftDialog.pagination.pageSize);
        };

        // 工时模板草稿标签页切换处理
        const handleWorkHourFormatDraftTabChange = (tabName) => {
            // 重置分页到第一页
            workHourFormatDraftDialog.pagination.pageNo = 1;
            // 根据标签页名称加载对应数据
            openWorkHourFormatDraftDialog(tabName, 1, workHourFormatDraftDialog.pagination.pageSize);
        };

        // ===== 系统大类/分组（System）管理 =====
        const sysCategories = ref([]);
        const sysCategoryLoading = ref(false);
        const sysCategoryDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            lockBizKey: null,
            sessionId: null,
            form: {
                id: null,
                categoryCode: '',
                categoryName: '',
                categoryNameEn: '',
                sortOrder: 1,
                status: 'ENABLED',
                creator: '管理员'
            },
            rules: {
                categoryCode: [ { required: true, message: '请输入大类编码', trigger: 'blur' } ],
                categoryName: [ { required: true, message: '请输入大类名称', trigger: 'blur' } ],
                status: [ { required: true, message: '请选择状态', trigger: 'change' } ],
                creator: [ { required: false, message: '请输入创建人', trigger: 'blur' } ]
            }
        });
        const sysGroups = ref([]);
        const sysGroupLoading = ref(false);
        const selectedSysCategoryId = ref(null);
        const sysGroupDialog = reactive({
            visible: false,
            isEdit: false,
            loading: false,
            lockBizKey: null,
            sessionId: null,
            form: {
                id: null,
                categoryId: null,
                groupCode: '',
                groupName: '',
                groupNameEn: '',
                sortOrder: 1,
                status: 'ENABLED',
                creator: '管理员'
            },
            rules: {
                categoryId: [ { required: true, message: '请选择所属大类', trigger: 'change' } ],
                groupCode: [ { required: true, message: '请输入分组编码', trigger: 'blur' } ],
                groupName: [ { required: true, message: '请输入分组名称', trigger: 'blur' } ],
                status: [ { required: true, message: '请选择状态', trigger: 'change' } ],
                creator: [ { required: false, message: '请输入创建人', trigger: 'blur' } ]
            }
        });

        const loadSysCategories = async () => {
            sysCategoryLoading.value = true;
            try {
                const data = await request('/api/v1/system/get_all_categories');
                sysCategories.value = Array.isArray(data) ? data : [];
            } catch (e) {
                sysCategories.value = [];
            } finally {
                sysCategoryLoading.value = false;
            }
        };
        const showCreateSysCategoryDialog = () => {
            sysCategoryDialog.visible = true;
            sysCategoryDialog.isEdit = false;
            sysCategoryDialog.form = {
                id: null,
                categoryCode: '',
                categoryName: '',
                categoryNameEn: '',
                sortOrder: 1,
                status: 'ENABLED',
                creator: '管理员'
            };
        };
        const editSysCategory = async (row) => {
            try {
                // 如果已经持有锁（已提交过草稿），直接打开弹窗
                if (editedSysCategories.value.has(row.id)) {
                    sysCategoryDialog.visible = true;
                    sysCategoryDialog.isEdit = true;
                    sysCategoryDialog.lockBizKey = row.id;
                    sysCategoryDialog.sessionId = null;
                    sysCategoryDialog.form = {
                        id: row.id,
                        categoryCode: row.categoryCode,
                        categoryName: row.categoryName,
                        categoryNameEn: row.categoryNameEn || '',
                        sortOrder: row.sortOrder,
                        status: row.status || 'ENABLED',
                        creator: row.creator || '管理员'
                    };
                    return;
                }
                
                // 获取编辑锁
                setScopeId(null, 'SYSTEM_CATEGORY');
                const res = await acquireEditLock(row.id, 30, 'SYSTEM_CATEGORY');
                if (!res || !res.success) {
                    ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                    return;
                }
                
                sysCategoryDialog.visible = true;
                sysCategoryDialog.isEdit = true;
                sysCategoryDialog.lockBizKey = row.id;
                sysCategoryDialog.sessionId = res.sessionId;
                sysCategoryDialog.form = {
                    id: row.id,
                    categoryCode: row.categoryCode,
                    categoryName: row.categoryName,
                    categoryNameEn: row.categoryNameEn || '',
                    sortOrder: row.sortOrder,
                    status: row.status || 'ENABLED',
                    creator: row.creator || '管理员'
                };
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };
        const submitSysCategory = async () => {
            try {
                sysCategoryDialog.loading = true;
                if (sysCategoryDialog.isEdit) {
                    await request('/api/v1/system/update_category', {
                        method: 'POST',
                        body: JSON.stringify({
                            categoryId: sysCategoryDialog.form.id,
                            categoryCode: sysCategoryDialog.form.categoryCode,
                            categoryName: sysCategoryDialog.form.categoryName,
                            categoryNameEn: sysCategoryDialog.form.categoryNameEn,
                            sortOrder: sysCategoryDialog.form.sortOrder,
                            status: sysCategoryDialog.form.status
                        })
                    });
                    ElMessage.success('更新成功');
                    // 标记为已编辑，下次不释放锁
                    if (sysCategoryDialog.lockBizKey) {
                        editedSysCategories.value.add(sysCategoryDialog.lockBizKey);
                    }
                } else {
                    await request('/api/v1/system/create_category', {
                        method: 'POST',
                        body: JSON.stringify({
                            categoryCode: sysCategoryDialog.form.categoryCode,
                            categoryName: sysCategoryDialog.form.categoryName,
                            categoryNameEn: sysCategoryDialog.form.categoryNameEn,
                            sortOrder: sysCategoryDialog.form.sortOrder,
                            creator: sysCategoryDialog.form.creator
                        })
                    });
                    ElMessage.success('创建成功');
                }
                // 提交成功后设置标志，关闭时不释放锁
                sysCategoryKeepLockOnClose.value = true;
                sysCategoryDialog.visible = false;
                await loadSysCategories();
                // 如果当前在系统分组页，刷新分组
                if (selectedSysCategoryId.value) await loadSysGroupsByCategory(selectedSysCategoryId.value);
            } catch (e) {
                ElMessage.error(e?.message || '操作失败');
            } finally {
                sysCategoryDialog.loading = false;
            }
        };
        const deleteSysCategory = async (row) => {
            try {
                // 如果已经持有锁，直接删除
                if (!editedSysCategories.value.has(row.id)) {
                    // 获取编辑锁
                    setScopeId(null, 'SYSTEM_CATEGORY');
                    const res = await acquireEditLock(row.id, 30, 'SYSTEM_CATEGORY');
                    if (!res || !res.success) {
                        ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                        return;
                    }
                }
                
                await ElMessageBox.confirm(`确定删除大类 "${row.categoryName}" 吗？`, '删除确认', { type: 'warning' });
                await request(`/api/v1/system/delete_category?categoryId=${row.id}`, { method: 'POST' });
                ElMessage.success('删除成功');
                // 删除成功后，从已编辑集合中移除
                editedSysCategories.value.delete(row.id);
                await loadSysCategories();
                if (selectedSysCategoryId.value === row.id) {
                    selectedSysCategoryId.value = null;
                    sysGroups.value = [];
                }
            } catch (e) {
                if (e !== 'cancel') ElMessage.error(e?.message || '删除失败');
            }
        };

        const loadSysGroupsByCategory = async (categoryId) => {
            if (!categoryId) { sysGroups.value = []; return; }
            sysGroupLoading.value = true;
            try {
                const data = await request(`/api/v1/system/get_groups_by_category?categoryId=${categoryId}`);
                sysGroups.value = Array.isArray(data) ? data : [];
            } catch (e) {
                sysGroups.value = [];
            } finally {
                sysGroupLoading.value = false;
            }
        };
        const showCreateSysGroupDialog = () => {
            if (!selectedSysCategoryId.value) {
                ElMessage.warning('请先选择左侧系统大类');
                return;
            }
            sysGroupDialog.visible = true;
            sysGroupDialog.isEdit = false;
            sysGroupDialog.form = {
                id: null,
                categoryId: selectedSysCategoryId.value,
                groupCode: '',
                groupName: '',
                groupNameEn: '',
                sortOrder: 1,
                status: 'ENABLED',
                creator: '管理员'
            };
        };
        const editSysGroup = async (row) => {
            try {
                // 如果已经持有锁（已提交过草稿），直接打开弹窗
                if (editedSysGroups.value.has(row.id)) {
                    sysGroupDialog.visible = true;
                    sysGroupDialog.isEdit = true;
                    sysGroupDialog.lockBizKey = row.id;
                    sysGroupDialog.sessionId = null;
                    sysGroupDialog.form = {
                        id: row.id,
                        categoryId: row.categoryId,
                        groupCode: row.groupCode,
                        groupName: row.groupName,
                        groupNameEn: row.groupNameEn || '',
                        sortOrder: row.sortOrder,
                        status: row.status || 'ENABLED',
                        creator: row.creator || '管理员'
                    };
                    return;
                }
                
                // 获取编辑锁
                setScopeId(null, 'SYSTEM_GROUP');
                const res = await acquireEditLock(row.id, 30, 'SYSTEM_GROUP');
                if (!res || !res.success) {
                    ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                    return;
                }
                
                sysGroupDialog.visible = true;
                sysGroupDialog.isEdit = true;
                sysGroupDialog.lockBizKey = row.id;
                sysGroupDialog.sessionId = res.sessionId;
                sysGroupDialog.form = {
                    id: row.id,
                    categoryId: row.categoryId,
                    groupCode: row.groupCode,
                    groupName: row.groupName,
                    groupNameEn: row.groupNameEn || '',
                    sortOrder: row.sortOrder,
                    status: row.status || 'ENABLED',
                    creator: row.creator || '管理员'
                };
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };
        const submitSysGroup = async () => {
            try {
                sysGroupDialog.loading = true;
                if (sysGroupDialog.isEdit) {
                    await request('/api/v1/system/update_group', {
                        method: 'POST',
                        body: JSON.stringify({
                            groupId: sysGroupDialog.form.id,
                            categoryId: sysGroupDialog.form.categoryId,
                            groupCode: sysGroupDialog.form.groupCode,
                            groupName: sysGroupDialog.form.groupName,
                            groupNameEn: sysGroupDialog.form.groupNameEn,
                            sortOrder: sysGroupDialog.form.sortOrder,
                            status: sysGroupDialog.form.status
                        })
                    });
                    ElMessage.success('更新成功');
                    // 标记为已编辑，下次不释放锁
                    if (sysGroupDialog.lockBizKey) {
                        editedSysGroups.value.add(sysGroupDialog.lockBizKey);
                    }
                } else {
                    await request('/api/v1/system/create_group', {
                        method: 'POST',
                        body: JSON.stringify({
                            categoryId: sysGroupDialog.form.categoryId,
                            groupCode: sysGroupDialog.form.groupCode,
                            groupName: sysGroupDialog.form.groupName,
                            groupNameEn: sysGroupDialog.form.groupNameEn,
                            sortOrder: sysGroupDialog.form.sortOrder,
                            creator: sysGroupDialog.form.creator
                        })
                    });
                    ElMessage.success('创建成功');
                }
                // 提交成功后设置标志，关闭时不释放锁
                sysGroupKeepLockOnClose.value = true;
                sysGroupDialog.visible = false;
                await loadSysGroupsByCategory(sysGroupDialog.form.categoryId);
            } catch (e) {
                ElMessage.error(e?.message || '操作失败');
            } finally {
                sysGroupDialog.loading = false;
            }
        };
        const deleteSysGroup = async (row) => {
            try {
                // 如果已经持有锁，直接删除
                if (!editedSysGroups.value.has(row.id)) {
                    // 获取编辑锁
                    setScopeId(null, 'SYSTEM_GROUP');
                    const res = await acquireEditLock(row.id, 30, 'SYSTEM_GROUP');
                    if (!res || !res.success) {
                        ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                        return;
                    }
                }
                
                await ElMessageBox.confirm(`确定删除分组 "${row.groupName}" 吗？`, '删除确认', { type: 'warning' });
                await request(`/api/v1/system/delete_group?groupId=${row.id}`, { method: 'POST' });
                ElMessage.success('删除成功');
                // 删除成功后，从已编辑集合中移除
                editedSysGroups.value.delete(row.id);
                await loadSysGroupsByCategory(row.categoryId);
            } catch (e) {
                if (e !== 'cancel') ElMessage.error(e?.message || '删除失败');
            }
        };

        const getCategoryNameById = (cid) => {
            const cat = (sysCategories.value || []).find(c => c.id === cid);
            return cat ? cat.categoryName : '';
        };

        // ======== 车系/车型 ========
        const carSeries = ref([]);
        const seriesLoading = ref(false);
        const carModels = ref([]);
        const modelLoading = ref(false);
        
        // 记录已进入草稿锁定状态的车系ID（持久锁定，提交审核前不释放）
        const permanentlyLockedCarSeries = new Set();
        
        // 记录已进入草稿锁定状态的车型ID（持久锁定，提交审核前不释放）
        const permanentlyLockedCarModels = new Set();
        
        // 车系分页参数
        const seriesPagination = reactive({
            pageNo: 1,
            pageSize: 10,
            total: 0,
            totalPages: 0
        });
        
        // 车型分页参数
        const modelPagination = reactive({
            pageNo: 1,
            pageSize: 10,
            total: 0,
            totalPages: 0
        });
        
        // 车型查询条件
        const modelQuery = reactive({
            seriesId: null,
            code: '',
            nameKeyword: '',
            descriptionKeyword: '',
            brand: '',
            powerType: '',
            status: ''
        });
        
        // 车型图标：根据 iconPath 生成下载地址（统一文件下载接口）
        const getModelIconUrl = (iconPath) => {
            if (!iconPath) return '';
            const params = new URLSearchParams({ filePath: iconPath });
            return `${API_BASE}/api/v1/file/download?${params.toString()}`;
        };
        
        // 通用文件下载直链
        const getFileDownloadUrl = (filePath) => {
            if (!filePath) return '';
            const params = new URLSearchParams({ filePath });
            return `${API_BASE}/api/v1/file/download?${params.toString()}`;
        };
        
        // 图标加载失败占位
        const handleIconError = (e) => {
            e.target.onerror = null;
            e.target.style.background = '#f5f7fa';
            e.target.style.border = '1px solid #ebeef5';
            e.target.style.objectFit = 'contain';
            e.target.alt = 'no image';
            e.target.src = 'data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="%23909399" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="18" height="18" rx="2" ry="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="M21 15l-5-5L5 21"/></svg>';
        };
        const seriesDialog = reactive({
            visible: false,
            loading: false,
            isEdit: false,
            lockBizKey: null,  // 当前持有的锁对应的业务key
            sessionId: null,   // 当前会话ID
            form: {
                seriesId: null,
                seriesCode: '',
                seriesName: '',
                brand: '',
                description: ''
            },
            rules: {
                seriesCode: [ { required: true, message: '请输入车系编码', trigger: 'blur' } ],
                seriesName: [ { required: true, message: '请输入车系名称', trigger: 'blur' } ],
                brand: [ { required: true, message: '请输入品牌', trigger: 'blur' } ]
            }
        });
        const modelDialog = reactive({
            visible: false,
            loading: false,
            isEdit: false,
            lockBizKey: null,  // 当前持有的锁对应的业务key
            sessionId: null,   // 当前会话ID
            form: {
                modelId: null,
                seriesId: null,
                modelCode: '',
                modelName: '',
                powerType: '',
                brand: '',
                description: '',
                bizId: '',
                file: null
            },
            rules: {
                seriesId: [ { required: true, message: '请选择车系', trigger: 'change' } ],
                modelCode: [ { required: true, message: '请输入车型编码', trigger: 'blur' } ],
                modelName: [ { required: true, message: '请输入车型名称', trigger: 'blur' } ],
                powerType: [ { required: true, message: '请选择动力类型', trigger: 'change' } ],
                brand: [ { required: true, message: '请输入品牌', trigger: 'blur' } ]
            }
        });
        const seriesFormRef = ref(null);
        const modelFormRef = ref(null);

        const loadCarSeries = async (pageNo = 1, pageSize = 10) => {
            seriesLoading.value = true;
            try {
                const result = await request('/api/v1/series/query_series_page', {
                    method: 'POST',
                    body: JSON.stringify({
                        pageNo: pageNo,
                        pageSize: pageSize
                    })
                });
                carSeries.value = Array.isArray(result.series) ? result.series : [];
                seriesPagination.pageNo = result.pageNo || 1;
                seriesPagination.pageSize = result.pageSize || 10;
                seriesPagination.total = result.total || 0;
                seriesPagination.totalPages = result.totalPages || 0;
            } catch (e) {
                carSeries.value = [];
            } finally {
                seriesLoading.value = false;
            }
        };
        
        const loadCarModels = async (pageNo = 1, pageSize = 10) => {
            // 如果没有选择车系，不加载车型
            if (!modelQuery.seriesId) {
                carModels.value = [];
                modelPagination.pageNo = 1;
                modelPagination.pageSize = pageSize;
                modelPagination.total = 0;
                modelPagination.totalPages = 0;
                return;
            }
            
            modelLoading.value = true;
            try {
                const result = await request('/api/v1/series/model/query_model_page', {
                    method: 'POST',
                    body: JSON.stringify({
                        seriesId: modelQuery.seriesId,
                        code: modelQuery.code || null,
                        nameKeyword: modelQuery.nameKeyword || null,
                        descriptionKeyword: modelQuery.descriptionKeyword || null,
                        brand: modelQuery.brand || null,
                        powerType: modelQuery.powerType || null,
                        status: modelQuery.status || null,
                        pageNo: pageNo,
                        pageSize: pageSize
                    })
                });
                carModels.value = Array.isArray(result.models) ? result.models : [];
                modelPagination.pageNo = result.pageNo || 1;
                modelPagination.pageSize = result.pageSize || 10;
                modelPagination.total = result.total || 0;
                modelPagination.totalPages = result.totalPages || 0;
            } catch (e) {
                carModels.value = [];
                ElMessage.error(e?.message || '加载车型列表失败');
            } finally {
                modelLoading.value = false;
            }
        };
        
        const handleSeriesPageChange = (pageNo) => {
            loadCarSeries(pageNo, seriesPagination.pageSize);
        };
        
        const handleSeriesSizeChange = (pageSize) => {
            seriesPagination.pageSize = pageSize;
            loadCarSeries(1, pageSize);
        };
        
        const handleModelPageChange = (pageNo) => {
            loadCarModels(pageNo, modelPagination.pageSize);
        };
        
        const handleModelSizeChange = (pageSize) => {
            modelPagination.pageSize = pageSize;
            loadCarModels(1, pageSize);
        };
        
        // 车系选择变化时重新加载车型
        const handleModelSeriesChange = () => {
            loadCarModels(1, modelPagination.pageSize);
        };
        
        // 车型搜索
        const searchModels = () => {
            loadCarModels(1, modelPagination.pageSize);
        };
        
        // 重置车型搜索
        const resetModelSearch = () => {
            modelQuery.code = '';
            modelQuery.nameKeyword = '';
            modelQuery.descriptionKeyword = '';
            modelQuery.brand = '';
            modelQuery.powerType = '';
            modelQuery.status = '';
            if (modelQuery.seriesId) {
                loadCarModels(1, modelPagination.pageSize);
            }
        };
        
        // 对话框关闭时释放锁
        const onSeriesDialogClosed = async () => {
            const bizKey = seriesDialog.lockBizKey;
            
            // 如果这条数据已经进入草稿锁定状态，不释放锁
            if (bizKey && permanentlyLockedCarSeries.has(bizKey)) {
                console.log(`车系[${bizKey}]已进入草稿锁定状态，不释放锁`);
                seriesDialog.lockBizKey = null;
                seriesDialog.sessionId = null;
                return;
            }
            
            // 否则正常释放锁（用户取消或未提交）
            if (bizKey) {
                console.log(`车系[${bizKey}]未提交，释放锁`);
                await releaseEditLock(bizKey, 'CAR_SERIES');
                seriesDialog.lockBizKey = null;
                seriesDialog.sessionId = null;
            }
        };

        // 对话框关闭时释放锁
        const onModelDialogClosed = async () => {
            const bizKey = modelDialog.lockBizKey;
            
            // 如果这条数据已经进入草稿锁定状态，不释放锁
            if (bizKey && permanentlyLockedCarModels.has(bizKey)) {
                console.log(`车型[${bizKey}]已进入草稿锁定状态，不释放锁`);
                modelDialog.lockBizKey = null;
                modelDialog.sessionId = null;
                return;
            }
            
            // 否则正常释放锁（用户取消或未提交）
            if (bizKey) {
                console.log(`车型[${bizKey}]未提交，释放锁`);
                await releaseEditLock(bizKey, 'CAR_MODEL');
                modelDialog.lockBizKey = null;
                modelDialog.sessionId = null;
            }
        };

        const showCreateSeriesDialog = () => {
            seriesDialog.visible = true;
            seriesDialog.loading = false;
            seriesDialog.isEdit = false;
            seriesDialog.lockBizKey = null;
            seriesDialog.sessionId = null;
            seriesDialog.form = {
                seriesId: null,
                seriesCode: '',
                seriesName: '',
                brand: '',
                description: ''
            };
        };
        
        const showEditSeriesDialog = async (row) => {
            try {
                // 获取编辑锁
                const res = await acquireEditLock(row.seriesId, 30, 'CAR_SERIES');
                if (!res || !res.success) {
                    ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                    return;
                }
                
                // 设置scopeId（用于区分不同车系的草稿）
                setScopeId(row.seriesId, 'CAR_SERIES');
                
                seriesDialog.visible = true;
                seriesDialog.loading = false;
                seriesDialog.isEdit = true;
                seriesDialog.lockBizKey = row.seriesId;  // 记录锁对应的业务key
                seriesDialog.sessionId = res.sessionId;  // 记录会话ID
                seriesDialog.form = {
                    seriesId: row.seriesId,
                    seriesCode: row.seriesCode,
                    seriesName: row.seriesName,
                    brand: row.brand,
                    description: row.description
                };
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };
        
        const showCreateModelDialog = async () => {
            // 先确保车系列表已加载
            if (!carSeries.value || carSeries.value.length === 0) await loadCarSeries();
            modelDialog.visible = true;
            modelDialog.loading = false;
            modelDialog.isEdit = false;
            modelDialog.lockBizKey = null;
            modelDialog.sessionId = null;
            modelDialog.form = {
                modelId: null,
                seriesId: null,
                modelCode: '',
                modelName: '',
                powerType: '',
                brand: '',
                description: '',
                bizId: generateUuidV4(),
                file: null
            };
        };
        
        const showEditModelDialog = async (row) => {
            try {
                // 获取编辑锁
                const res = await acquireEditLock(row.modelId, 30, 'CAR_MODEL');
                if (!res || !res.success) {
                    ElMessageBox.alert(`该记录正被 ${formatLockHolder(res)} 编辑，预计释放：${res?.expireTime || '-'}。`, '占用中', { type: 'info' });
                    return;
                }
                
                // 设置scopeId（格式：CAR_SERIES:{seriesId}:CAR_MODEL）
                currentScopeId.value = `CAR_SERIES:${row.seriesId}:CAR_MODEL`;
                
                // 确保车系列表已加载
                if (!carSeries.value || carSeries.value.length === 0) await loadCarSeries();
                
                modelDialog.visible = true;
                modelDialog.loading = false;
                modelDialog.isEdit = true;
                modelDialog.lockBizKey = row.modelId;  // 记录锁对应的业务key
                modelDialog.sessionId = res.sessionId;  // 记录会话ID
                modelDialog.form = {
                    modelId: row.modelId,
                    seriesId: row.seriesId,
                    modelCode: row.modelCode,
                    modelName: row.modelName,
                    powerType: row.powerTypeCode,
                    brand: row.brand,
                    description: row.description,
                    bizId: generateUuidV4(), // 每次编辑都生成新的bizId用于文件上传任务追踪
                    file: null
                };
            } catch (e) {
                console.error('获取编辑锁失败:', e);
                ElMessage.error(e?.message || '获取编辑锁失败');
            }
        };
        const handleModelIconChange = (uploadFile) => {
            try {
                if (!uploadFile || !uploadFile.raw) {
                    modelDialog.form.file = null;
                    return;
                }
                modelDialog.form.file = uploadFile.raw;
            } catch (e) {
                console.error('选择图标文件失败', e);
                ElMessage.error('选择图标文件失败');
                modelDialog.form.file = null;
            }
        };

        const submitSeries = async () => {
            try {
                if (seriesFormRef.value) await seriesFormRef.value.validate();
                seriesDialog.loading = true;
                
                if (seriesDialog.isEdit) {
                    // 更新车系
                    await request('/api/v1/series/update_series', {
                        method: 'POST',
                        body: JSON.stringify({
                            seriesId: seriesDialog.form.seriesId,
                            seriesCode: seriesDialog.form.seriesCode,
                            seriesName: seriesDialog.form.seriesName,
                            brand: seriesDialog.form.brand,
                            description: seriesDialog.form.description
                        })
                    });
                    ElMessage.success('更新车系成功');
                    // 编辑模式：记录到持久锁定集合，后续不再释放锁
                    const bizKey = seriesDialog.form.seriesId;
                    permanentlyLockedCarSeries.add(bizKey);
                    console.log(`车系[${bizKey}]进入草稿锁定状态，后续不再释放锁`);
                    seriesDialog.lockBizKey = null;
                    seriesDialog.sessionId = null;
                } else {
                    // 创建车系
                    await request('/api/v1/series/create_series', {
                        method: 'POST',
                        body: JSON.stringify({
                            seriesCode: seriesDialog.form.seriesCode,
                            seriesName: seriesDialog.form.seriesName,
                            brand: seriesDialog.form.brand,
                            description: seriesDialog.form.description
                        })
                    });
                    ElMessage.success('创建车系成功');
                }
                
                seriesDialog.visible = false;
                await loadCarSeries(seriesPagination.pageNo, seriesPagination.pageSize);
            } catch (e) {
                if (e !== 'cancel') ElMessage.error(e?.message || (seriesDialog.isEdit ? '更新车系失败' : '创建车系失败'));
            } finally {
                seriesDialog.loading = false;
            }
        };
        
        const submitModel = async () => {
            try {
                if (modelFormRef.value) await modelFormRef.value.validate();
                
                if (modelDialog.isEdit) {
                    // 更新车型 - 使用FormData支持文件上传
                    modelDialog.loading = true;
                    const fd = new FormData();
                    fd.append('bizId', modelDialog.form.bizId);
                    fd.append('modelId', modelDialog.form.modelId);
                    fd.append('modelCode', modelDialog.form.modelCode);
                    fd.append('modelName', modelDialog.form.modelName);
                    fd.append('powerType', modelDialog.form.powerType);
                    fd.append('description', modelDialog.form.description || '');
                    // 如果用户选择了新图标文件，添加到FormData
                    if (modelDialog.form.file) {
                        fd.append('iconFile', modelDialog.form.file);
                    }
                    
                    await request('/api/v1/series/update_model', {
                        method: 'POST',
                        body: fd,
                        isFormData: true
                    });
                    ElMessage.success(modelDialog.form.file ? '更新车型及图标成功' : '更新车型成功');
                    
                    // 编辑模式：记录到持久锁定集合，后续不再释放锁
                    const bizKey = modelDialog.form.modelId;
                    permanentlyLockedCarModels.add(bizKey);
                    console.log(`车型[${bizKey}]进入草稿锁定状态，后续不再释放锁`);
                    modelDialog.lockBizKey = null;
                    modelDialog.sessionId = null;
                } else {
                    // 创建车型
                    if (!modelDialog.form.file) {
                        ElMessage.error('请先选择车型图标文件');
                        return;
                    }
                    // 设置scopeId（格式：CAR_SERIES:{seriesId}:CAR_MODEL）
                    currentScopeId.value = `CAR_SERIES:${modelDialog.form.seriesId}:CAR_MODEL`;
                    
                    modelDialog.loading = true;
                    const fd = new FormData();
                    fd.append('bizId', modelDialog.form.bizId);
                    fd.append('seriesId', modelDialog.form.seriesId);
                    fd.append('modelCode', modelDialog.form.modelCode);
                    fd.append('modelName', modelDialog.form.modelName);
                    fd.append('powerType', modelDialog.form.powerType);
                    fd.append('brand', modelDialog.form.brand);
                    fd.append('description', modelDialog.form.description || '');
                    fd.append('file', modelDialog.form.file);
                    await request('/api/v1/series/create_model', {
                        method: 'POST',
                        body: fd,
                        isFormData: true
                    });
                    ElMessage.success('创建车型成功');
                }
                
                modelDialog.visible = false;
                await loadCarModels(modelPagination.pageNo, modelPagination.pageSize);
            } catch (e) {
                if (e !== 'cancel') ElMessage.error(e?.message || (modelDialog.isEdit ? '更新车型失败' : '创建车型失败'));
            } finally {
                modelDialog.loading = false;
            }
        };
        
        const deleteSeries = async (row) => {
            try {
                // 先获取编辑锁
                const lockResult = await acquireEditLock(row.seriesId, 30, 'CAR_SERIES');
                if (!lockResult || !lockResult.success) {
                    const lockHolder = lockResult?.lockedHolderDisplayName || lockResult?.lockHolder || '其他用户';
                    const expireTime = lockResult?.expireTime || '-';
                    ElMessageBox.alert(`该记录正被 ${lockHolder} 编辑，预计释放：${expireTime}。`, '占用中', { type: 'info' });
                    return;
                }
                
                await ElMessageBox.confirm(`确定删除车系 "${row.seriesName}" 吗？`, '删除确认', { type: 'warning' });
                await request(`/api/v1/series/delete_series?seriesId=${row.seriesId}`, { method: 'POST' });
                
                // 删除成功，记录到持久锁定集合，不释放锁（数据进入草稿状态）
                permanentlyLockedCarSeries.add(row.seriesId);
                console.log(`车系[${row.seriesId}]删除成功，进入草稿锁定状态`);
                ElMessage.success('删除成功，数据已保存为草稿，提交审核前将保持锁定');
                await loadCarSeries(seriesPagination.pageNo, seriesPagination.pageSize);
            } catch (e) {
                // 操作失败或取消，检查是否需要释放锁
                // 如果这条数据已经在草稿锁定状态，不释放锁
                if (!permanentlyLockedCarSeries.has(row.seriesId)) {
                    if (e !== 'cancel') {
                        ElMessage.error(e?.message || '删除车系失败');
                    }
                    try {
                        await releaseEditLock(row.seriesId, 'CAR_SERIES');
                        console.log(`车系[${row.seriesId}]操作取消/失败，释放锁`);
                    } catch (err) {
                        console.error('释放锁失败:', err);
                    }
                }
            }
        };
        
        const deleteModel = async (row) => {
            try {
                // 先获取编辑锁
                const lockResult = await acquireEditLock(row.modelId, 30, 'CAR_MODEL');
                if (!lockResult || !lockResult.success) {
                    const lockHolder = lockResult?.lockedHolderDisplayName || lockResult?.lockHolder || '其他用户';
                    const expireTime = lockResult?.expireTime || '-';
                    ElMessageBox.alert(`该记录正被 ${lockHolder} 编辑，预计释放：${expireTime}。`, '占用中', { type: 'info' });
                    return;
                }
                
                await ElMessageBox.confirm(`确定删除车型 "${row.modelName}" 吗？`, '删除确认', { type: 'warning' });
                await request(`/api/v1/series/model/delete_model?modelId=${row.modelId}`, { method: 'POST' });
                
                // 删除成功，记录到持久锁定集合，不释放锁（数据进入草稿状态）
                permanentlyLockedCarModels.add(row.modelId);
                console.log(`车型[${row.modelId}]删除成功，进入草稿锁定状态`);
                ElMessage.success('删除成功，数据已保存为草稿，提交审核前将保持锁定');
                await loadCarModels(modelPagination.pageNo, modelPagination.pageSize);
            } catch (e) {
                // 操作失败或取消，检查是否需要释放锁
                // 如果这条数据已经在草稿锁定状态，不释放锁
                if (!permanentlyLockedCarModels.has(row.modelId)) {
                    if (e !== 'cancel') {
                        ElMessage.error(e?.message || '删除车型失败');
                    }
                    try {
                        await releaseEditLock(row.modelId, 'CAR_MODEL');
                        console.log(`车型[${row.modelId}]操作取消/失败，释放锁`);
                    } catch (err) {
                        console.error('释放锁失败:', err);
                    }
                }
            }
        };

        const downloadExplodedViewFile = async () => {
            try {
                const path = usageDetailDialog.explodedViewImg || usageDetailDialog.downloadUrl;
                if (!path) {
                    ElMessage.warning('暂无爆炸图可下载');
                    return;
                }
                
                ElMessage.info('正在下载爆炸图...');
                
                const url = getFileDownloadUrl(path);
                const res = await fetch(url, {
                    method: 'GET',
                    headers: {
                        'Accept': 'application/octet-stream',
                        'x-user-name': (() => { const u = (currentUser.value || '').trim(); if (!u) { window.location.href = 'login.html'; throw new Error('未登录，请先登录'); } return u; })(),
                        ...(() => { const sid = (currentSessionId.value || (() => { try { return localStorage.getItem('sessionId'); } catch { return null; } })()); return sid ? { 'x-session-id': String(sid) } : {}; })()
                    }
                });
                
                if (!res.ok) throw new Error(`下载失败: ${res.status}`);
                
                const blob = await res.blob();
                const contentDisposition = res.headers.get('Content-Disposition');
                let filename = 'exploded-view.png';
                
                // 尝试从响应头获取文件名
                if (contentDisposition) {
                    const filenameMatch = contentDisposition.match(/filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/);
                    if (filenameMatch && filenameMatch[1]) {
                        filename = filenameMatch[1].replace(/['"]/g, '');
                    }
                } else {
                    // 从路径中提取文件名
                    const pathParts = path.split('/');
                    if (pathParts.length > 0) {
                        filename = pathParts[pathParts.length - 1];
                    }
                }
                
                const a = document.createElement('a');
                const objectUrl = window.URL.createObjectURL(blob);
                a.href = objectUrl;
                a.download = filename;
                a.style.display = 'none';
                document.body.appendChild(a);
                a.click();
                window.URL.revokeObjectURL(objectUrl);
                document.body.removeChild(a);
                
                ElMessage.success('下载成功');
                console.log('下载爆炸图:', path, '文件名:', filename);
            } catch (e) {
                console.error('下载爆炸图失败:', e);
                ElMessage.error(e.message || '下载失败');
            }
        };

        return {
            // 响应式数据
            activeMenu,
            currentUser,
            currentSessionId,
            currentScopeId,
            apiBaseUrl,
            uploadHeaders,
            selectedGroupNode,
            selectedGroupUsages,
            selectedGroupUsagesLoading,
            mainKeepLockOnClose,
            subKeepLockOnClose,
            categoryKeepLockOnClose,
            itemKeepLockOnClose,
            editedCategories,
            editedItems,
            stats,
            categories,
            categoryLoading,
            categorySearch,
            configItems,
            itemLoading,
            selectedCategoryId,
            itemSearch,
            usages,
            usageLoading,
            usageQuery,
            systemGroups,
            allConfigItems,
            categoryDialog,
            itemDialog,
            usageDialog,

            // 模板和实例数据
            templates,
            templateLoading,
            templateQuery,
            instances,
            instanceLoading,
            instanceQuery,
            availableTemplates,
            availableInstances,
            templateDialog,
            templateNodeDialog,
            templateNodeEditDialog,
            templateDetailDialog,
            instanceDialog,
            instanceDetailDialog,
            instanceCompareDialog,
            contextMenu,
            nodeDialog,

            // 树形结构配置
            templateTreeProps,
            instanceTreeProps,

            // 工具方法
            getNodeTypeText,
            getNodeTypeColor,
            formatDateTime,
            formatStatus,
            statusTagType,
            fileStatusTagType,
            getIdPlaceholder,

            // 方法
            handleMenuSelect,
            loadDashboardData,
            loadCategories,
            searchCategories,
            clearSearch,
            refreshCategories,
            showCreateCategoryDialog,
            editCategory,
            submitCategory,
            deleteCategory,
            selectCategory,
            loadConfigItems,
            getModelIconUrl,
            getFileDownloadUrl,
            handleIconError,
            showCreateItemDialog,
            editItem,
            submitItem,
            deleteItem,
            searchItems,
            clearItemSearch,

            // 用法管理方法
            usages,
            usageLoading,
            usageQuery,
            usageDialog,
            usageDetailDialog,
            imageDialog,
            onUsageDetailTabClick,
            queryUsages,
            clearUsageQuery,
            showCreateUsageDialog,
            editUsage,
            submitUsage,
            viewUsageDetail,
            viewExplodedImage,
            deleteUsage,
            restoreUsage,
            handleFileChange,
            addCombination,
            removeCombination,
            loadConfigItemsForCategory,
            removeConfigItem,
            getConfigItemName,
            viewCombinationDetails,
            deleteCombination,
            downloadExplodedViewFile,
            editCurrentUsage,
            // 实例树快捷操作
            selectedCategoryNode,
            showAddGroupUnderSelectedCategory,
            onSelectCategoryForInstanceNode,
            onSelectGroupForInstanceNode,
            // 详情-新增配置组合
            combinationCreateDialog,
            showCreateCombinationDialog,
            submitCreateCombination,
            // 详情-编辑配置组合
            combinationEditDialog,
            showEditCombinationDialog,
            submitEditCombination,
            reloadUsageDetailIfOpen,
            
            // 用法备件关联方法
            relatedPartsLoading,
            combinationsLoading,
            batchUploadResultDialog,
            loadRelatedParts,
            searchRelatedParts,
            unbindPart,
            clearAllParts,
            downloadPartTemplate,
            beforePartUpload,
            uploadPartRelations,

            // 模板管理方法
            queryTemplates,
            clearTemplateQuery,
            showCreateTemplateDialog,
            editTemplate,
            copyTemplate,
            toggleTemplateStatus,
            viewTemplateDetail,
            deleteTemplate,
            showVersionManageDialog,
            activateVersion,
            disableVersion,
            deleteVersion,
            versionManageDialog,
            isActiveTemplateVersion,
            deleteTemplateDraft,
            submitTemplate,
            onTemplateDialogClosed,
            addTemplateNode,
            addChildTemplateNode,
            editTemplateNode,
            deleteTemplateNodeFromForm,
            submitTemplateNode,
            // 模板节点草稿操作方法
            editTemplateNodeDraft,
            submitTemplateNodeEdit,
            moveTemplateNode,
            deleteTemplateNode,
            deleteTemplateNodeDraft,
            toggleTemplateNodeStatus,
            refreshTemplateDetail,
            onTemplateNodeEditDialogClosed,
            selectedTemplateNode,
            templateViewMode,
            handleTemplateNodeClick,
            addTemplateGroupNode,
            expandAllTemplateNodes,
            collapseAllTemplateNodes,
            allowTemplateDrop,
            handleTemplateNodeDrop,

            // 实例管理方法
            queryInstances,
            clearInstanceQuery,
            showCreateInstanceDialog,
            onTemplateChange,
            editInstance,
            copyInstance,
            toggleInstancePublish,
            toggleInstanceStatus,
            viewInstanceDetail,
            compareInstance,
            // 实例版本管理
            instanceVersionManageDialog,
            showInstanceVersionManageDialog,
            activateInstanceVersion,
            disableInstanceVersion,
            deleteInstanceVersion,
            isActiveInstanceVersion,
            // 实例删除和恢复
            deleteInstance,
            restoreInstance,
            loadCompareData,
            getFormattedDiffLines,
            getDiffLineClass,
            expandAllDiffs,
            collapseAllDiffs,
            submitInstance,

            // 右键菜单方法
            hideContextMenu,
            handleTemplateNodeContextMenu,
            handleInstanceNodeContextMenu,
            handleInstanceNodeClick,
            onInstanceTreeNodeClick,
            showCreateUsageFromGroup,
            loadUsagesForGroup,
            addChildNode,
            editCurrentNode,
            deleteCurrentNode,
            moveNodeUp,
            moveNodeDown,
            addTemplateRootNode,
            addInstanceRootNode,
            expandAllInstanceNodes,
            collapseAllInstanceNodes,
            showAddNodeDialog,
            submitNode,
            getAllTreeNodes,
            getCategoryNameById,
            onSelectCategoryForNode,
            onSelectGroupForNode,
            moveNodeToServer,
            refreshTreeData,

            logout,

            // 表单引用
            categoryFormRef,
            itemFormRef,
            usageFormRef,
            createFromTemplateFormRef,

            // 树组件引用
            templateTreeRef,
            instanceTreeRef,

            // 备件管理相关数据和方法
            partSearch,
            parts,
            partLoading,
            partDialog,
            partDetailDialog,
            batchBindDialog,
            batchBindResultDialog,
            partFormRef,
            batchBindFormRef,
            uploadTemplateDialog,
            uploadTemplateFormRef,
            refreshParts,
            searchParts,
            clearPartSearch,
            showCreatePartDialog,
            editPart,
            submitPart,
            viewPartDetail,
            togglePartStatus,
            deletePart,
            showBatchBindHoursDialog,
            handleBatchBindFileChange,
            submitBatchBind,
            downloadPartHourTemplate,
            showUploadTemplateDialog,
            handleTemplateFileChange,
            submitUploadTemplate,
            unbindHour,

            // 工时管理相关数据和方法
            workHourSearch,
            workHours,
            workHourLoading,
            expandedWorkHours,
            subWorkHours,
            subWorkHourLoading,
            workHourPager,
            mainWorkHourDialog,
            subWorkHourDialog,
            workHourDetailDialog,
            workHourCompareDialog,
            batchUploadSubDialog,
            batchUploadResultDialog,
            uploadWorkHourTemplateDialog,
            createFromTemplateDialog,
            refreshWorkHours,
            searchWorkHours,
            clearWorkHourSearch,
            queryWorkHoursByPartId,
            goToWorkHoursForUsage,
            enterPartFromModel,
            enterWorkhourFromModel,
            handleWorkHourExpand,
            loadSubWorkHours,
            showCreateMainWorkHourDialog,
            showCreateFromTemplateDialog,
            loadAvailableWorkHourTemplates,
            searchMainTemplates,
            handleMainTemplatePageChange,
            handleMainTemplateSizeChange,
            loadSubWorkHourTemplates,
            searchSubTemplates,
            handleSubTemplatePageChange,
            handleSubTemplateSizeChange,
            addSubWorkHourFromTemplate,
            onTemplateSelected,
            addSubWorkHourRow,
            removeSubWorkHourRow,
            submitCreateFromTemplate,
            showCreateSubWorkHourDialog,
            submitMainWorkHour,
            submitSubWorkHour,
            editWorkHour,
            viewWorkHourDetail,
            compareDraftWithOriginal,
            toggleWorkHourStatus,
            deleteWorkHour,
            showBatchUploadSubWorkHoursDialog,
            handleBatchUploadFileChange,
            submitBatchUploadSub,
            downloadWorkHourTemplate,
            showUploadWorkHourTemplateDialog,
            handleWorkHourTemplateFileChange,
            submitUploadWorkHourTemplate,
            acquireEditLock,
            releaseEditLock,
            setScopeId,
            onMainDialogClosed,
            onSubDialogClosed,
            onCategoryDialogClosed,
            onPartDialogClosed,
            onItemDialogClosed,
            onSysCategoryDialogClosed,
            onSysGroupDialogClosed,
            setCurrentUsername,
            promptSwitchUser,
            draftDialog,
            openDraftDialog,
            handleDeleteDraft,
            handleDraftPageChange,
            handleDraftSizeChange,
            handleDraftTabChange,

            // 工时模板管理
            workHourFormats,
            workHourFormatLoading,
            workHourFormatSearch,
            workHourFormatPagination,
            workHourFormatDialog,
            workHourFormatBatchResultDialog,
            workHourFormatDraftDialog,
            workHourFormatCompareDialog,
            refreshWorkHourFormats,
            searchWorkHourFormats,
            clearWorkHourFormatSearch,
            handleWorkHourFormatPageChange,
            handleWorkHourFormatSizeChange,
            showCreateWorkHourFormatDialog,
            showEditWorkHourFormatDialog,
            onWorkHourFormatDialogClosed,
            submitWorkHourFormat,
            enableWorkHourFormat,
            disableWorkHourFormat,
            deleteWorkHourFormat,
            getWorkHourFormatRowClassName,
            downloadWorkHourFormatTemplate,
            handleWorkHourFormatBatchUploadSuccess,
            handleWorkHourFormatBatchUploadError,
            handleWorkHourFormatTemplateUploadSuccess,
            handleWorkHourFormatTemplateUploadError,
            openWorkHourFormatDraftDialog,
            handleDeleteWorkHourFormatDraft,
            compareWorkHourFormatDraftWithOriginal,
            handleWorkHourFormatDraftPageChange,
            handleWorkHourFormatDraftSizeChange,
            handleWorkHourFormatDraftTabChange,

            // 系统大类/分组管理
            sysCategories,
            sysCategoryLoading,
            sysCategoryDialog,
            sysGroups,
            sysGroupLoading,
            selectedSysCategoryId,
            sysGroupDialog,
            loadSysCategories,
            showCreateSysCategoryDialog,
            editSysCategory,
            submitSysCategory,
            deleteSysCategory,
            loadSysGroupsByCategory,
            showCreateSysGroupDialog,
            editSysGroup,
            submitSysGroup,
            deleteSysGroup,
            submitTemplateNode,

            // 车系/车型
            carSeries,
            seriesLoading,
            carModels,
            modelLoading,
            seriesDialog,
            modelDialog,
            seriesFormRef,
            modelFormRef,
            loadCarSeries,
            loadCarModels,
            showCreateSeriesDialog,
            onSeriesDialogClosed,
            showEditSeriesDialog,
            showCreateModelDialog,
            onModelDialogClosed,
            showEditModelDialog,
            submitSeries,
            submitModel,
            deleteSeries,
            deleteModel,
            handleModelIconChange,
            handleSeriesPageChange,
            handleSeriesSizeChange,
            handleModelPageChange,
            handleModelSizeChange,
            handleModelSeriesChange,
            searchModels,
            resetModelSearch,
            seriesPagination,
            modelPagination,
            modelQuery,
            getModelIconUrl,
            handleIconError,

            selectedGroupUsagesDialogVisible
        };
    }
});

// 使用 Element Plus
app.use(ElementPlus);

// 挂载应用
app.mount('#app');
