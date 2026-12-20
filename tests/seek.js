// Exercise the card's actual expressions with representative Kiosk bindings.
const assert = require('node:assert/strict');
const card = require('../assets/cards/stream.json');
function find(node) {
  if (!node || typeof node !== 'object') return;
  return node.type === 'vector' ? node : Object.values(node).map(find).find(Boolean);
}
const {ops, view_box} = find(card);
const hit = ops.find(op => op.name === 'scrub');
const {drag} = hit;
assert.deepEqual([hit.x,hit.y,hit.w,hit.h], [0,0,...view_box]);
assert.equal(drag.axis, 'x');
assert.equal(drag.on_change.perform_action, 'media_player.media_seek');
assert.equal(drag.on_change.target.entity_id, '=config.entity');
const player = {active:true, duration:240, progress:0.4};
const entity = {attributes:{supported_features: 3}};
const config = {entity:'media_player.test'};
const clamp = (v,a,b) => Math.max(a,Math.min(v,b));
const {max,floor} = Math;
function run(expression, value) {
  const input = {scrub:value};
  return eval(expression.slice(1));
}
assert.ok(run(hit.visible));
const line = ops.filter(op => op.type === 'line').pop();
assert.equal(run(line.x2,null),192);
for (const [touch,seconds] of [[0,0],[250,60],[500,120],[750,180],[1000,239]]) {
  assert.equal(run(drag.on_change.data.seek_position,touch),seconds);
  assert.equal(run(line.x2,touch),480*touch/1000);
}
entity.attributes.supported_features=1;
assert.ok(!run(hit.visible));
entity.attributes.supported_features=2;
player.duration=null;
assert.ok(!run(hit.visible));

for (const layout of card.child.children) {
  const taps = [];
  function collect(node) {
    if (!node || typeof node !== 'object') return;
    if (node.tap) taps.push(node.tap);
    Object.values(node).forEach(collect);
  }
  collect(layout);
  assert.deepEqual(taps.map(t => t.command || t.perform_action || t.navigation_path),
    ['ks://plugin/ks-stream-player/details','previous','play_pause','next','mute',
     'media_player.shuffle_set','media_player.repeat_set','ks://plugin/ks-stream-player/details']);
  const entity = {attributes: {shuffle:false,repeat:'off'}};
  assert.equal(eval(taps[5].data.shuffle.slice(1)),true);
  for (const expected of ['all','one','off']) {
    entity.attributes.repeat=eval(taps[6].data.repeat.slice(1));
    assert.equal(entity.attributes.repeat,expected);
  }
}
