const api = require('../../utils/api')
const session = require('../../utils/session')
const course = require('../../utils/course')
const { showError, isBusinessError } = require('../../utils/request')
const { presentGoods, fenToYuan, chars, clientId } = require('../../utils/format')

function buyBlockReason(item) {
  const viewer = item.viewer || {}
  if (viewer.canBuy || viewer.isMine) return ''
  if (item.status === 'SOLD') return '已售出，不能再下单。'
  if (item.status === 'RESERVED' || item.status === 'MEETUP' || item.status === 'DISPUTED') {
    return '交易进行中，暂时不能下单。'
  }
  if (item.status === 'OFF_SHELF' || item.status === 'REMOVED') return '商品已下架，不能下单。'
  if (item.status === 'ON_SALE') return '校园认证通过后才能下单。'
  return '当前不能下单。'
}

Page({
  data: { item: {}, quote: null, quoteLoading: false, blockReason: '', canManagePhotos: false, error: '', courseMode: '' },
  onLoad(q) {
    this.id = q.id
    this._seq = 0
  },
  onShow() {
    if (!course.ensure()) return
    this.setData({ courseMode: course.get() })
    this.load()
  },
  load() {
    this._seq += 1
    const seq = this._seq
    this.setData({ error: '' })
    Promise.all([api.ensureMeta(), api.goodsDetail(this.id)])
      .then(([, g]) => {
        if (seq !== this._seq) return
        if (!course.allows(g)) {
          wx.showToast({
            title: course.name('course2') + '只看纸质书',
            icon: 'none'
          })
          setTimeout(() => {
            if (getCurrentPages().length > 1) wx.navigateBack()
            else wx.switchTab({ url: '/pages/index/index' })
          }, 400)
          return
        }
        const item = presentGoods(g)
        if (!item.viewer) item.viewer = {}
        if (!item.seller) item.seller = {}
        const mine = !!(item.viewer && item.viewer.isMine)
        const editable = item.status === 'ON_SALE' || item.status === 'OFF_SHELF'
        this.setData({
          item,
          blockReason: buyBlockReason(item),
          canManagePhotos: !!(mine && item.book && editable && item.photos && item.photos.length)
        })
      })
      .catch((err) => {
        if (seq !== this._seq) return
        this.setData({ error: (err && err.message) || '加载失败' })
        showError(err)
      })
  },
  delPhoto(e) {
    const fileId = e.currentTarget.dataset.id
    const role = e.currentTarget.dataset.role
    const item = this.data.item || {}
    const photos = item.photos || []
    if (!fileId || photos.length <= 1) {
      wx.showToast({ title: '至少留一张照片', icon: 'none' })
      return
    }
    const textbook = item.book && item.book.bookKind === 'TEXTBOOK'
    const required = role === 'COVER' || role === 'SPINE' || role === 'INNER' || (role === 'COPYRIGHT' && textbook)
    wx.showModal({
      title: '删除这张照片？',
      content: required && item.status === 'ON_SALE'
        ? '这是发布必需的角度。删掉后商品会改为已下架，补齐之前不能再上架。已有成交快照的书不能删照片。'
        : '已有成交快照的书不能删照片。至少留一张。',
      success: (r) => {
        if (!r.confirm) return
        api.deleteBookImage(item.id, fileId).then((g) => {
          const off = g && g.status === 'OFF_SHELF' && item.status === 'ON_SALE'
          wx.showToast({ title: off ? '照片不齐，已下架' : '已删除', icon: off ? 'none' : 'success' })
          this.load()
        }).catch(showError)
      }
    })
  },
  preview(e) {
    wx.previewImage({ current: e.currentTarget.dataset.src, urls: this.data.item.imageUrls })
  },
  onSellerAvatarErr() {
    if (this.data.item && this.data.item.sellerAvatar) {
      this.setData({ 'item.sellerAvatar': '' })
    }
  },
  loadQuote() {
    if (this.data.quoteLoading) return
    this.setData({ quoteLoading: true, quote: null })
    return api
      .quote(this.id)
      .then((q) => {
        const available = !!(q && q.available && q.suggestedPrice != null && q.reason)
        this.setData({
          quote: {
            available,
            priceText: available ? fenToYuan(q.suggestedPrice) : '',
            reason: available ? q.reason : '',
            hint: (q && (q.hint || q.disclaimer)) || '暂无建议价',
            disclaimer: (q && q.disclaimer) || '仅供参考'
          }
        })
      })
      .catch((err) => {
        const hint = err && err.code === 'AI_DAILY_QUOTA'
          ? '今日建议价次数已用完，每日限 20 次，北京时间明日零点恢复。'
          : '建议价获取失败，请稍后重试。'
        this.setData({ quote: { available: false, hint } })
      })
      .finally(() => {
        this.setData({ quoteLoading: false })
      })
  },
  buy() {
    if (this._buying) return
    this._buying = true
    wx.showModal({
      title: '确认下单？',
      content: '将按当前标价生成待支付订单，15 分钟内完成模拟付款。建议价不能作为成交价。',
      success: (r) => {
        if (!r.confirm) {
          this._buying = false
          return
        }
        if (!this._orderKey) this._orderKey = clientId('ord')
        wx.showLoading({ title: '下单中', mask: true })
        api
          .createOrder(this.data.item.id, this._orderKey)
          .then((order) => {
            this._orderKey = ''
            wx.hideLoading()
            const id = order.id || order.orderId
            wx.navigateTo({ url: '/pages/order-detail/order-detail?id=' + id })
          })
          .catch((err) => {
            if (isBusinessError(err)) this._orderKey = ''
            wx.hideLoading()
            if (err && err.data && err.data.myOrderId) {
              wx.navigateTo({ url: '/pages/order-detail/order-detail?id=' + err.data.myOrderId })
              return
            }
            showError(err)
          })
          .finally(() => {
            this._buying = false
          })
      },
      fail: () => {
        this._buying = false
      }
    })
  },
  openOrder() {
    wx.navigateTo({ url: '/pages/order-detail/order-detail?id=' + this.data.item.viewer.activeOrderId })
  },
  edit() {
    if (this.data.item && this.data.item.book) {
      wx.showToast({ title: '纸质书成色不能在这里改', icon: 'none' })
      return
    }
    session.setEditGoods(this.data.item.id)
    wx.switchTab({ url: '/pages/publish/publish' })
  },
  openSeller() {
    const id = this.data.item.seller && this.data.item.seller.id
    if (id) wx.navigateTo({ url: '/pages/user/user?id=' + id })
  },
  report() {
    wx.showModal({
      title: '举报商品',
      editable: true,
      placeholderText: '说明 1–300 字',
      success: (m) => {
        if (!m.confirm) return
        const description = (m.content || '').trim()
        if (chars(description) < 1 || chars(description) > 300) {
          wx.showToast({ title: '说明 1–300 字', icon: 'none' })
          return
        }
        wx.showModal({
          title: '上传凭证',
          content: '可以上传 0–3 张图片，每张不超过 20MB。',
          confirmText: '选择图片',
          cancelText: '直接提交',
          success: (ask) => {
            const send = (ids) => {
              api
                .report({
                  goodsId: Number(this.data.item.id),
                  description,
                  evidenceFileIds: ids || []
                })
                .then(() => wx.showToast({ title: '已提交', icon: 'success' }))
                .catch(showError)
            }
            if (!ask.confirm) {
              send([])
              return
            }
            api.pickFiles('EVIDENCE', 3).then(send).catch(showError)
          }
        })
      }
    })
  }
})
