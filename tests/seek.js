// Exercise the card's actual expressions with representative Kiosk bindings.
const assert = require('node:assert/strict');
const card = require('../assets/cards/stream.json');
function find(node) {
  if (!node || typeof node !== 'object') return;
  return node.type === 'vector' && node.view_box ? node : Object.values(node).map(find).find(Boolean);
}
const {ops, view_box} = find(card);
const hit = ops.find(op => op.name === 'scrub');
const {drag} = hit;
assert.deepEqual([hit.x,hit.y,hit.w,hit.h], [0,0,...view_box]);
assert.equal(drag.axis, 'x');
assert.equal(drag.on_change.perform_action, 'media_player.media_seek');
assert.equal(drag.on_change.target.entity_id, '=target_id');
const player = {active:true, duration:240, progress:0.4};
const source = {attributes:{supported_features: 3}};
const target_id = "media_player.test";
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
source.attributes.supported_features=1;
assert.ok(!run(hit.visible));
source.attributes.supported_features=2;
player.duration=null;
assert.ok(!run(hit.visible));

for (const layout of card.child.children) {
  const taps = [];
  function collect(node) {
    if (!node || typeof node !== 'object') return;
    if (node.tap) taps.push(node.tap);
    Object.values(node).forEach(collect);
  }
  collect(layout.children[1]);
  assert.deepEqual(taps.map(t => t.command || t.perform_action || t.navigation_path),
    ['previous','play_pause','next','mute',
     'media_player.shuffle_set','media_player.repeat_set','ks://plugin/ks-stream-player/queue','ks://plugin/ks-stream-player/lyrics']);
  const source = {attributes: {shuffle:false,repeat:'off'}};
  assert.equal(eval(taps[4].data.shuffle.slice(1)),true);
  for (const expected of ['all','one','off']) {
    source.attributes.repeat=eval(taps[5].data.repeat.slice(1));
    assert.equal(source.attributes.repeat,expected);
  }
}

// Exercise the exact automatic card bindings during transfers and stale updates.
function resolve(config, player, stream, title, artist=null) {
  const data={stream};
  const attr=(id,key)=>key==='media_title'?title:artist;
  const entity=id=>({id});
  const manual=eval(card.let.manual.slice(1));
  const candidate=eval(card.let.candidate.slice(1));
  const target_id=eval(card.let.target_id.slice(1));
  return eval(card.let.source.slice(1))?.id ?? null;
}
const playing={active:true,name:'Den',title:'Hello'};
const stream={allowed:true,name:'Den',title:'Hello',speaker:'media_player.den'};
assert.equal(resolve({},playing,stream,'Hello'),stream.speaker);
assert.equal(resolve({entity:''},playing,stream,'Hello'),stream.speaker);
assert.equal(resolve({},playing,stream,'Previous'),null);
assert.equal(resolve({},playing,{},'Hello'),null);
assert.equal(resolve({}, {...playing,name:'Kitchen'},stream,'Hello'),null);
assert.equal(resolve({}, {...playing,active:false},stream,'Hello'),null);
assert.equal(resolve({}, {...playing,title:'New'},stream,'New'),null);
assert.equal(resolve(config,playing,stream,'Hello'),config.entity);

assert.equal(resolve(config,playing,stream,'Previous'),null);
assert.equal(resolve(config,{...playing,artist:'A'},stream,'Hello','B'),null);
assert.equal(resolve(config,{...playing,active:false},stream,'Hello'),null);
assert.equal(resolve(config,{...playing,title:''},stream,''),null);
assert.equal(resolve(config,playing,{...stream,allowed:false},'Hello'),null);
assert.equal(card.child.visible,'=data.stream.allowed == true');

// Counter widths depend on duration and scale only, including minute boundaries.
for(const layout of card.child.children) {
  const [elapsed,wave,left]=layout.children[1].children[3].children;
  assert.equal(wave.type,'vector');
  const data={layout:{scale:1.1}}, config={bleed:true,compact:false};
  const {ceil,min}=Math;
  for(const duration of [259,601,7500]){
    const player={duration,position:0};
    for(const side of [elapsed,left]){
      assert.equal(side.type,'box');
      assert.equal(side.child.max_lines,1);
      const width=eval(side.width.slice(1));
      for(player.position of [1,11,58,59,60,61,179,180,181,199,duration-1]){
        assert.equal(eval(side.width.slice(1)),width);
      }
    }
  }
}

// Scroll and tap share the same row geometry, independent of seek gestures.
for(const layout of card.child.children) {
  const panel=layout.children[0].children.at(-1);
  const queue=panel.child.children.find(block=>block.type==='vector');
  const group=queue.ops[0], repeat=group.ops[0], tap=repeat.ops.at(-1);
  assert.equal(group.scroll.axis,'y');
  assert.equal(group.clip.h,'=box.h');
  assert.equal(repeat.items,'=data.panel.rows');
  assert.equal(tap.type,'hit');
  assert.equal(tap.drag,undefined);
  for(const side of [190,320,600]){
    const rh=eval(queue.let.rh.slice(1)), index=54, item={key:'selected'};
    const data={panel:{rows:Array(55)}}, len=v=>v.length;
    assert.ok(rh>=48);
    assert.ok(Math.abs(eval(group.scroll.height.slice(1))-eval(tap.y.slice(1))-eval(tap.h.slice(1)))<0.001);
    assert.equal(eval(tap.tap.navigation_path.slice(1)),'ks://plugin/ks-stream-player/choose/selected');
  }
}

for(const layout of card.child.children) {
  const art=layout.children[0].children;
  const proxy=art[2], queue=art.at(-1).child.children[2];
  const data={panel:{rows:[]}},len=x=>x.length,slice=(v,a,b)=>v.slice(a,b);
  const player={title:'Same',artist:'Bush',artwork:'native'};
  const source={attributes:{entity_picture:'proxy',media_title:'Same',media_artist:'Bush'}};
  const visibleImages=()=>art.filter(b=>b.type==='image' && eval(b.visible.slice(1)));
  data.stream={};
  assert.deepEqual(visibleImages(),[art[1]]);
  data.stream.coverRetry=true;
  assert.deepEqual(visibleImages(),[art[3]]);
  for(const mode of ['lyrics','queue']){
    data.panel.mode=mode;
    assert.deepEqual(visibleImages(),[]);
  }
  data.panel.mode='';
  player.artwork=null;
  assert.deepEqual(visibleImages(),[proxy]);
  assert.equal(eval(proxy.visible.slice(1)),true);
  source.attributes.media_artist='Kate Bush';
  assert.equal(eval(proxy.visible.slice(1)),false);
  assert.equal(eval(queue.visible.slice(1)),false);
  const item={title:'Title'.repeat(9),artist:'Band'}, box={w:150},rh=52;
  const labels=queue.ops[0].ops[0].ops;
  assert.ok(eval(labels[1].text.slice(1)).endsWith('…'));
  assert.equal(eval(labels[2].text.slice(1)),'Band');
}
