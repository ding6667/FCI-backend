# -*- coding: utf-8 -*-
"""向各业务域前端 API 追加扩展接口函数。"""
import os

BASE = r"E:\AAAmy\system-design\项目文件夹\fci-frontend\src\api\biz"

APPEND = {
    "art.ts": """

/* ---------------- 扩展：分级标准 / 商品图册 ---------------- */
export const listGradeStandardAdmin = (categoryId?: string | number) =>
  bizRequest<unknown>('art', { method: 'GET', url: '/grade-standards', params: { categoryId } })
export const saveGradeStandard = (body: Record<string, unknown>) =>
  bizRequest<unknown>('art', { method: 'POST', url: '/grade-standards', data: body })
export const deleteGradeStandard = (id: string | number) =>
  bizRequest<unknown>('art', { method: 'DELETE', url: `/grade-standards/${id}` })
export const listProductImages = (productId: string | number) =>
  bizRequest<unknown>('art', { method: 'GET', url: '/product-images', params: { productId } })
export const saveProductImage = (body: Record<string, unknown>) =>
  bizRequest<unknown>('art', { method: 'POST', url: '/product-images', data: body })
export const deleteProductImage = (id: string | number) =>
  bizRequest<unknown>('art', { method: 'DELETE', url: `/product-images/${id}` })
""",
    "pur.ts": """

/* ---------------- 扩展：供应商评分 / 补货因子 / 预约窗口 ---------------- */
export const listSupplierScores = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('pur', { method: 'GET', url: '/supplier-scores', params })
export const refreshSupplierScores = (period?: string) =>
  bizRequest<unknown>('pur', { method: 'POST', url: '/supplier-scores:refresh', params: { period } })
export const replenishSuggestionsExt = (storeId?: string | number) =>
  bizRequest<unknown>('pur', { method: 'GET', url: '/replenish-suggestions/ext', params: { storeId } })
export const deliveryWindowCheck = (params: { storeId: string | number; arriveDate: string; timeWindow: string }) =>
  bizRequest<unknown>('pur', { method: 'GET', url: '/delivery-appointments:window-check', params })
""",
    "stk.ts": """

/* ---------------- 扩展：盘点确认调账 / 转制果切 ---------------- */
export const confirmStocktake = (id: string | number) =>
  bizRequest<unknown>('stk', { method: 'POST', url: `/stocktakes/${id}:confirm` })
export const adjustStocktake = (id: string | number) =>
  bizRequest<unknown>('stk', { method: 'POST', url: `/stocktakes/${id}:adjust` })
export const reprocessWaste = (body: { recipeId: number; batchId: number; portions: number; operatorEmpId?: number }) =>
  bizRequest<unknown>('stk', { method: 'POST', url: '/waste-records:reprocess', data: body })
""",
    "store.ts": """

/* ---------------- 扩展：离线收银 / 退换货代理 / 排班校验 / 小票 ---------------- */
export const createOfflineTrade = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/offline-trades', data: body })
export const syncOfflineTrades = () =>
  bizRequest<unknown>('store', { method: 'POST', url: '/offline-trades:sync' })
export const listOfflineTrades = (storeId?: string | number) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/offline-trades', params: { storeId } })
export const proxyAfterSale = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/after-sales:proxy', data: body })
export const checkScheduleConflict = (employeeId: string | number, workDate: string) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/shifts:schedule-check', params: { employeeId, workDate } })
export const printReceipt = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/receipts:print', data: body })
""",
    "omp.ts": """

/* ---------------- 扩展：购物车 / 投放位 / 平台拉单 ---------------- */
export const getCart = (memberId: string | number, storeId: string | number) =>
  bizRequest<unknown>('omp', { method: 'GET', url: '/cart', params: { memberId, storeId } })
export const addCartItem = (body: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'POST', url: '/cart/items', data: body })
export const updateCartItem = (id: string | number, qty: number) =>
  bizRequest<unknown>('omp', { method: 'PUT', url: `/cart/items/${id}`, data: { qty } })
export const deleteCartItem = (id: string | number) =>
  bizRequest<unknown>('omp', { method: 'DELETE', url: `/cart/items/${id}` })
export const listCampaignSlots = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'GET', url: '/campaign-slots', params })
export const saveCampaignSlot = (body: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'POST', url: '/campaign-slots', data: body })
export const mockPlatformPull = (platformId?: string | number) =>
  bizRequest<unknown>('omp', { method: 'POST', url: '/platform-orders:mock-pull', params: { platformId } })
""",
    "oms.ts": """

/* ---------------- 扩展：退货复检 / 责任判定 / 履约路由 / 评价聚合 ---------------- */
export const listReturnReceipts = (ticketNo?: string) =>
  bizRequest<unknown>('oms', { method: 'GET', url: '/return-receipts', params: { ticketNo } })
export const createReturnReceipt = (body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: '/return-receipts', data: body })
export const inspectReturnReceipt = (id: string | number, body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/return-receipts/${id}:inspect`, data: body })
export const decideLiability = (ticketNo: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/after-sales/${ticketNo}:liability`, data: body })
export const listFulfillmentPolicies = () =>
  bizRequest<unknown>('oms', { method: 'GET', url: '/fulfillment-policies' })
export const saveFulfillmentPolicy = (body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: '/fulfillment-policies', data: body })
export const routeOrder = (orderNo: string) =>
  bizRequest<unknown>('oms', { method: 'GET', url: `/orders/${orderNo}:route` })
export const orderReviewStats = (storeId?: string | number) =>
  bizRequest<unknown>('oms', { method: 'GET', url: '/reviews/stats', params: { storeId } })
""",
    "crm.ts": """

/* ---------------- 扩展：团购分佣 / 成长值 ---------------- */
export const listGroupBuys = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'GET', url: '/group-buys', params })
export const createGroupBuy = (body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: '/group-buys', data: body })
export const joinGroupBuy = (id: string | number, body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: `/group-buys/${id}:join`, data: body })
export const completeGroupBuy = (id: string | number) =>
  bizRequest<unknown>('crm', { method: 'POST', url: `/group-buys/${id}:complete` })
export const listGroupCommissions = (id: string | number) =>
  bizRequest<unknown>('crm', { method: 'GET', url: `/group-buys/${id}/commissions` })
export const listGrowthRecords = (memberId: string | number) =>
  bizRequest<unknown>('crm', { method: 'GET', url: '/growth-records', params: { memberId } })
export const addGrowthRecord = (body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: '/growth-records', data: body })
export const relevelMember = (id: string | number) =>
  bizRequest<unknown>('crm', { method: 'POST', url: `/members/${id}:relevel` })
export const requestBudgetApproval = (id: string | number, body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: `/outreach-tasks/${id}:budget-approval`, data: body })
""",
    "fin.ts": """

/* ---------------- 扩展：报表导出 / 发票 mock / 支付 mock / 成本审批 ---------------- */
export function exportReportCsv(params: { from?: string; to?: string; storeId?: string | number }) {
  const token = localStorage.getItem('fci_access_token') || ''
  const query = new URLSearchParams()
  if (params.from) query.set('from', params.from)
  if (params.to) query.set('to', params.to)
  if (params.storeId) query.set('storeId', String(params.storeId))
  return fetch(`/api/fin/reports/export?${query.toString()}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  }).then(async (res) => {
    if (!res.ok) throw new Error(`导出失败：${res.status}`)
    const blob = await res.blob()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `report_${params.from || 'all'}_${params.to || 'now'}.csv`
    a.click()
    URL.revokeObjectURL(url)
  })
}
export const mockIssueInvoice = (id: string | number) =>
  bizRequest<unknown>('fin', { method: 'POST', url: `/invoices/${id}:mock-issue` })
export const mockPrepay = (body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/payments:mock-prepay', data: body })
export const costApprovalCheck = (params: { skuId: string | number; newCost: number; storeId?: string | number }) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/sku-costs:approval-check', params })
""",
}

for fname, block in APPEND.items():
    path = os.path.join(BASE, fname)
    text = open(path, encoding="utf-8").read()
    marker = block.strip().splitlines()[0]
    if marker in text:
        print("skip", fname)
        continue
    open(path, "a", encoding="utf-8", newline="\n").write(block)
    print("append", fname)