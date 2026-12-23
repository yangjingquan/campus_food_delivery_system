const DAY = 86400000;
const BEIJING_OFFSET = 8 * 3600000;

function timeOfDay(value) {
  if (!/^([01]\d|2[0-3]):[0-5]\d$/.test(value)) return NaN;
  const [hours, minutes] = value.split(':').map(Number);
  return (hours * 60 + minutes) * 60000;
}

// 用服务器时间校准设备时钟，按北京时间计算下一次开餐或休息的时间。
function status(config, now = Date.now()) {
  const start = timeOfDay(config.serviceStart);
  const end = timeOfDay(config.serviceEnd);
  if (!(start < end)) return { closed: true };
  const time = (now + (config.clockOffsetMs || 0) + BEIJING_OFFSET) % DAY;
  const closed = time < start || time >= end;
  const next = time < start ? start : time < end ? end : DAY + start;
  return { closed, delay: next - time };
}

function watch(page, config) {
  clearTimeout(page.deliveryTimer);
  page.deliveryConfig = config;
  function update() {
    if (page.visible === false) return;
    const { closed, delay } = status(config);
    const changed = page.data.deliveryClosed !== closed;
    if (changed) {
      page.setData({ deliveryClosed: closed });
      if (closed && page.data.fulfillmentType !== 'pickup' && page.data.optionSheet) {
        page.setData({ optionSheet: null });
      }
      if (!page.data.loading && !page.data.loadError) page.refreshCart?.();
    }
    if (delay) page.deliveryTimer = setTimeout(update, delay);
  }
  update();
}

function stop(page) {
  page.visible = false;
  clearTimeout(page.deliveryTimer);
}

// 在点击时复核，避免系统延迟执行定时器时仍能加购或提交。
function closed(page) {
  return status(page.deliveryConfig || {}).closed;
}

function canOrder(page, merchant) {
  return !!merchant?.open && (page.data.fulfillmentType === 'pickup' || !closed(page));
}

const lifecycle = {
  onShow() { this.visible = true; this.load(); },
  onHide() { stop(this); },
  onUnload() { stop(this); }
};

module.exports = { status, watch, stop, closed, canOrder, lifecycle };
