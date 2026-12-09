const api = require('../../../utils/api')
const adminSession = require('../../../utils/admin-session')
const { showError } = require('../../../utils/request')
const { labelOf, chars } = require('../../../utils/format')

const STATUS_LABEL = {
  QUEUED: '排队中',
  RUNNING: '识别中',
  DONE: '已完成',
  NEED_RETAKE: '需补拍',
  FAILED: '识别失败'
}

function percent(value) {
  const n = Number(value)
  return isFinite(n) ? n / 10 : 0
}

function decorate(row) {
  const defects = row.defects || []
  const photos = (row.photos || []).map((photo) => ({
    fileId: photo.fileId,
    url: photo.url || photo.thumbUrl || '',
    roleLabel: labelOf('bookPhotoRole', photo.role) || '照片',
    marks: defects.filter((item) => item && item.fileId === photo.fileId && item.width && item.height).map((item) => ({
      style: 'left:' + percent(item.x) + '%;top:' + percent(item.y) + '%;width:' + percent(item.width) + '%;height:' + percent(item.height) + '%;'
    }))
  }))
  const defectNames = []
  defects.forEach((item) => {
    const name = labelOf('bookDefect', item && item.type)
    if (name && name !== '未知' && defectNames.indexOf(name) < 0) defectNames.push(name)
  })
  const gradeLabel = row.grade ? labelOf('bookGrade', row.grade) : ''
  const finished = row.status === 'DONE' || row.status === 'NEED_RETAKE' || row.status === 'FAILED'
  return {
    assessmentId: row.assessmentId,
    sellerId: row.sellerId,
    title: row.title || '',
    status: row.status,
    statusLabel: STATUS_LABEL[row.status] || row.status || '',
    kindLabel: labelOf('bookKind', row.bookKind) || '纸质书',
    gradeText: row.grade ? row.grade + (gradeLabel ? ' ' + gradeLabel : '') : '',
    confidenceText: row.confidence == null ? '' : row.confidence + (row.lowConfidence ? '，把握不够' : ''),
    capReason: row.capReason || '',
    hint: row.hint || '',
    disclaimer: row.disclaimer || '',
    defectText: defectNames.join('、'),
    inspectNote: row.inspectNote || '',
    photos,
    canInspect: finished,
    waiting: row.status === 'QUEUED' || row.status === 'RUNNING'
  }
}

Page({
  data: { item: {}, note: '' },
  onLoad(q) { this.id = q.id },
  onShow() {
    if (!adminSession.ensure()) return
    api.ensureMeta().catch(() => {}).then(() => this.load())
  },
  onNote(e) { this.setData({ note: e.detail.value }) },
  preview(e) {
    const urls = (this.data.item.photos || []).map((item) => item.url).filter(Boolean)
    const current = e.currentTarget.dataset.src
    if (!current || !urls.length) return
    wx.previewImage({ current, urls })
  },
  load() {
    api.adminBookAssessment(this.id).then((row) => {
      this.setData({ item: decorate(row || {}) })
    }).catch(showError)
  },
  inspect() {
    const note = (this.data.note || '').trim()
    if (chars(note) < 2 || chars(note) > 100) {
      wx.showToast({ title: '说明 2–100 字', icon: 'none' })
      return
    }
    wx.showModal({
      title: '记录这次抽检？',
      content: '只保存说明，不改档位，也不作为终裁。',
      success: (r) => {
        if (!r.confirm) return
        api.inspectBook(this.id, note).then((row) => {
          wx.showToast({ title: '已记录', icon: 'success' })
          this.setData({ note: '', item: decorate(row || {}) })
        }).catch(showError)
      }
    })
  }
})
