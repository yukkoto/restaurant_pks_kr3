'use strict';
const $=id=>document.getElementById(id);
const state={token:null,user:null,page:0,size:20,orders:[],selected:new Map(),customers:[],usersPage:0,auditPage:0,preview:null,settings:{},noteOrder:null};
const statusNames={NEW:'Новый',COOKING:'Готовится',SERVED:'Подан',PAID:'Оплачен',CANCELLED:'Отменён'};
const priorityNames={NONE:'Завершён',LOW:'Обычный',MEDIUM:'Средний',HIGH:'Высокий'};
const roleNames={VIEWER:'Просмотр',EDITOR:'Редактирование',ADMIN:'Администратор'};
const money=value=>Number(value).toLocaleString('ru-RU',{minimumFractionDigits:2,maximumFractionDigits:2})+' ₽';
const date=value=>value?new Date(value).toLocaleString('ru-RU'):'—';
const admin=()=>state.user?.roles.includes('ADMIN');
const edit=()=>admin()||state.user?.roles.includes('EDITOR');
function node(tag,text,cls){const n=document.createElement(tag);if(text!==undefined)n.textContent=text;if(cls)n.className=cls;return n;}
function notify(text,bad=false){$('notice').hidden=false;$('notice').className='notice'+(bad?' bad':'');$('notice').textContent=text;}
function describe(data){return [data.message,...Object.entries(data.validationErrors||{}).map(([k,v])=>`${k}: ${v}`),data.correlationId?`Код обращения: ${data.correlationId}`:''].filter(Boolean).join('\n');}
let refreshFlight=null;
async function refresh(){
 if(!refreshFlight)refreshFlight=(async()=>{
  const r=await fetch('/api/auth/refresh',{method:'POST',credentials:'same-origin',headers:{'Content-Type':'application/json'},body:'{}'});
  if(!r.ok){state.token=null;state.user=null;return false;}
  const data=await r.json();state.token=data.accessToken;state.user=data.user;return true;
 })().finally(()=>refreshFlight=null);
 return refreshFlight;
}
async function api(path,{method='GET',body,blob=false,retry=true,headers={}}={}){
 const h={...headers};if(state.token)h.Authorization='Bearer '+state.token;
 if(body!==undefined && !(body instanceof FormData))h['Content-Type']='application/json';
 const r=await fetch('/api'+path,{method,credentials:'same-origin',headers:h,body:body===undefined?undefined:body instanceof FormData?body:JSON.stringify(body)});
 if(r.status===401 && retry && !path.startsWith('/auth/login')){
  if(await refresh())return api(path,{method,body,blob,retry:false,headers});
  signedOut();throw new Error('Сессия завершена. Войдите снова.');
 }
 if(!r.ok){const data=await r.json().catch(()=>({message:'Не удалось выполнить запрос'}));throw new Error(describe(data));}
 if(r.status===204)return null;return blob?r.blob():r.json();
}
function lock(button,disabled){button.dataset.locked=disabled?'1':'0';button.disabled=disabled;}
function action(button,operation){button.addEventListener('click',async()=>{button.disabled=true;try{await operation();}catch(e){notify(e.message,true);}finally{button.disabled=button.dataset.locked==='1';}});}
function permissions(){document.querySelectorAll('[data-admin]').forEach(n=>n.hidden=!admin());document.querySelectorAll('[data-edit]').forEach(n=>n.hidden=!edit());$('identity').textContent=state.user.displayName+' · '+state.user.roles.map(r=>roleNames[r]).join(', ');}
function signedOut(){state.token=null;state.user=null;$('application').hidden=true;$('loginScreen').hidden=false;document.querySelectorAll('dialog[open]').forEach(d=>d.close());}
async function activate(){
 $('loginScreen').hidden=true;$('application').hidden=false;permissions();
 if(state.user.passwordChangeRequired){passwordForm(true);return;}
 [state.customers,state.settings]=await Promise.all([api('/customers'),api('/settings')]);
 fillCustomerFilter();await showPage('orders');
}
$('loginForm').addEventListener('submit',async e=>{
 e.preventDefault();const f=e.target;const b=f.querySelector('button');b.disabled=true;$('loginError').textContent='';
 try{const r=await fetch('/api/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},credentials:'same-origin',body:JSON.stringify({email:f.email.value,password:f.password.value,clientType:'WEB'})});
  const data=await r.json();if(!r.ok)throw new Error(describe(data));state.token=data.accessToken;state.user=data.user;f.password.value='';await activate();
 }catch(error){$('loginError').textContent=error.message;}finally{b.disabled=false;}
});
action($('logoutButton'),async()=>{await fetch('/api/auth/logout',{method:'POST',credentials:'same-origin',headers:{'Content-Type':'application/json'},body:'{}'});signedOut();});
function fillCustomerFilter(){const select=$('customerFilter');const value=select.value;select.replaceChildren(new Option('Все клиенты',''));state.customers.forEach(c=>select.add(new Option(c.name+' · '+c.phone,c.id)));select.value=value;}
async function loadCustomers(){state.customers=await api('/customers');fillCustomerFilter();const rows=$('customersBody');rows.replaceChildren();
 for(const c of state.customers){const tr=node('tr');tr.append(node('td',c.name),node('td',c.phone),node('td',c.active?'Активен':'Отключён'));const td=node('td');if(admin())td.append(button('Изменить',()=>customerForm(c)));tr.append(td);rows.append(tr);}empty(rows,4);
}
async function showPage(page){
 if(['users','audit'].includes(page)&&!admin())return;
 document.querySelectorAll('.page').forEach(n=>n.hidden=n.id!==page+'Page');document.querySelectorAll('[data-page]').forEach(n=>n.classList.toggle('active',n.dataset.page===page));
 if(page==='orders')await loadOrders();if(page==='customers')await loadCustomers();if(page==='analytics')await loadAnalytics();if(page==='users')await loadUsers();if(page==='audit')await loadAudit();
}
document.querySelectorAll('[data-page]').forEach(b=>action(b,()=>showPage(b.dataset.page)));
function button(text,callback,cls){const b=node('button',text,cls);b.type='button';action(b,callback);return b;}
function empty(body,span){if(!body.children.length){const td=node('td','Записей нет');td.colSpan=span;const tr=node('tr');tr.append(td);body.append(tr);}}
function filters(){const values=Object.fromEntries(new FormData($('filters')));delete values.sort;if(!values.total){delete values.total;delete values.totalOp;}return new URLSearchParams(Object.entries(values).filter(([,v])=>v!==''));}
async function loadOrders(){
 state.selected.clear();$('selectAll').checked=false;selection();
 const params=filters();params.set('page',state.page);params.set('size',state.size);params.set('sort',$('filters').elements.sort.value);
 const data=await api('/orders?'+params);state.orders=data.content;const body=$('ordersBody');body.replaceChildren();
 for(const o of data.content){const tr=node('tr');const selectionCell=node('td');const check=document.createElement('input');check.type='checkbox';check.setAttribute('aria-label','Выбрать '+o.externalId);check.disabled=!edit();check.addEventListener('change',()=>{if(check.checked)state.selected.set(o.id,o.version);else state.selected.delete(o.id);selection();});selectionCell.append(check);tr.append(selectionCell);
  const code=node('td',o.externalId);code.append(node('small',date(o.createdAt)));tr.append(code);
  const customer=node('td',o.customerName);customer.append(node('small',o.customerPhone));tr.append(customer);
  const contents=node('td','Стол '+o.tableNumber);const description=node('small',o.description,'description');description.title=o.description;contents.append(description);tr.append(contents,node('td',money(o.total)));
  const status=node('td');status.append(node('span',statusNames[o.status],'badge '+o.status));if(o.archived)status.append(node('small','В архиве'));if(o.vip)status.append(node('small','VIP'));tr.append(status);
  const priority=node('td');priority.append(node('span',priorityNames[o.priority],'badge '+o.priority),node('small',o.tags.join(', ')));tr.append(priority);
  const commands=node('td');const group=node('div',undefined,'actions');group.append(button(edit()&&!o.archived?'Открыть / изменить':'Карточка',async()=>orderForm(await api('/orders/'+o.id))),button('Заметки',()=>loadNotes(o)));
  if(edit())group.append(button(o.archived?'Восстановить':'В архив',async()=>{
   if(!confirm(o.archived?'Восстановить заказ '+o.externalId+'?':'Переместить заказ '+o.externalId+' в архив?'))return;
   await api('/orders/'+o.id+(o.archived?'/restore':'')+'?version='+o.version,{method:o.archived?'POST':'DELETE'});await loadOrders();notify(o.archived?'Заказ восстановлен':'Заказ в архиве');
  }));
  if(admin()&&o.archived&&state.settings.permanentDeleteEnabled&&['NEW','CANCELLED'].includes(o.status))group.append(button('Удалить навсегда',async()=>{
   if(!confirm('Окончательно удалить заказ '+o.externalId+' вместе с заметками?'))return;
   await api('/orders/'+o.id+'/permanent?version='+o.version,{method:'DELETE',headers:{'X-Confirm-Delete':'DELETE'}});await loadOrders();notify('Заказ удалён');
  },'danger'));
  commands.append(group);tr.append(commands);body.append(tr);
 }
 empty(body,8);$('orderCount').textContent='Найдено заказов: '+data.totalElements;$('orderPage').textContent=`${data.totalPages?data.page+1:0} / ${data.totalPages}`;lock($('ordersPrev'),data.first);lock($('ordersNext'),data.last);
}
function selection(){$('selectedCount').textContent='Выбрано: '+state.selected.size;}
$('selectAll').addEventListener('change',e=>{$('ordersBody').querySelectorAll('input[type=checkbox]').forEach((c,i)=>{if(c.disabled)return;c.checked=e.target.checked;const o=state.orders[i];if(c.checked)state.selected.set(o.id,o.version);else state.selected.delete(o.id);});selection();});
$('filters').addEventListener('submit',e=>{e.preventDefault();state.page=0;loadOrders().catch(e=>notify(e.message,true));});
action($('resetFilters'),async()=>{$('filters').reset();state.page=0;await loadOrders();});
action($('ordersPrev'),async()=>{state.page--;await loadOrders();});action($('ordersNext'),async()=>{state.page++;await loadOrders();});
$('pageSize').addEventListener('change',()=>{state.size=Number($('pageSize').value);state.page=0;loadOrders().catch(e=>notify(e.message,true));});
action($('runBulk'),async()=>{
 if(!state.selected.size)throw new Error('Выберите строки таблицы');if(!confirm('Применить действие к '+state.selected.size+' заказам?'))return;
 const result=await api('/orders/bulk',{method:'POST',body:{ids:[...state.selected.keys()],versions:Object.fromEntries(state.selected),action:$('bulkAction').value,status:$('bulkStatus').value,tag:$('bulkTag').value}});
 await loadOrders();notify(`Выполнено: ${result.succeeded} из ${result.requested}`+result.failures.map(x=>'\n'+x.id+': '+x.message).join(''),result.failures.length>0);
});
let editorSubmit=null,editorBusy=false;
function form(title,fields,submit,savable=true){
 $('editorTitle').textContent=title;$('editorFields').replaceChildren();$('editorError').textContent='';editorSubmit=submit;$('saveEditor').hidden=!savable;
 for(const f of fields){const label=node('label',f.label,f.wide?'wide':f.type==='checkbox'?'check':'');let input;
  if(f.type==='select'){input=document.createElement('select');for(const [value,text]of f.options)input.add(new Option(text,value));}
  else if(f.type==='textarea')input=document.createElement('textarea');else{input=document.createElement('input');input.type=f.type||'text';}
  input.name=f.name;if(f.type==='checkbox')input.checked=!!f.value;else input.value=f.value??'';
  input.disabled=!!f.disabled;input.required=!!f.required;if(f.max)input.maxLength=f.max;if(f.min!==undefined)input.min=f.min;if(f.maxNumber!==undefined)input.max=f.maxNumber;if(f.step)input.step=f.step;
  if(input.type==='password')input.autocomplete=f.name==='currentPassword'?'current-password':'new-password';label.append(input);if(f.help)label.append(node('small',f.help));$('editorFields').append(label);
 }
 if(!$('editorDialog').open)$('editorDialog').showModal();
}
$('editorForm').addEventListener('submit',async e=>{e.preventDefault();if(editorBusy||!editorSubmit)return;editorBusy=true;$('saveEditor').disabled=true;$('editorError').textContent='';const values={};for(const input of e.target.elements)if(input.name)values[input.name]=input.type==='checkbox'?input.checked:input.value;
 try{await editorSubmit(values);$('editorDialog').close();}catch(error){$('editorError').textContent=error.message;}finally{editorBusy=false;$('saveEditor').disabled=false;}
});
for(const id of ['closeEditor','cancelEditor'])$(id).addEventListener('click',()=>{if(!editorBusy)$('editorDialog').close();});$('editorDialog').addEventListener('cancel',e=>{if(editorBusy)e.preventDefault();});
function orderForm(o=null){
 if(!state.customers.length){notify('Сначала администратору нужно добавить клиента',true);return;}
 const locked=!!o&&o.status!=='NEW';const readonly=!!o?.archived||!edit();const choices=o?[o.status,...({NEW:['COOKING','CANCELLED'],COOKING:['SERVED','CANCELLED'],SERVED:['PAID']}[o.status]||[])]:['NEW'];
 form(o?'Заказ '+o.externalId:'Новый заказ',[
  {name:'externalId',label:'Номер заказа',value:o?.externalId,required:true,max:100,disabled:locked||readonly},
  {name:'customerId',label:'Клиент',type:'select',value:o?.customerId,required:true,disabled:locked||readonly,options:state.customers.filter(c=>c.active||c.id===o?.customerId).map(c=>[c.id,c.name+' · '+c.phone])},
  {name:'tableNumber',label:'Стол (1–20)',type:'number',min:1,maxNumber:20,step:'1',value:o?.tableNumber??1,required:true,disabled:locked||readonly},
  {name:'total',label:'Сумма, руб.',type:'number',min:0.01,maxNumber:99999999.99,step:'.01',value:o?.total,required:true,disabled:locked||readonly},
  {name:'description',label:'Состав заказа',type:'textarea',value:o?.description,required:true,max:500,wide:true,disabled:locked||readonly},
  {name:'status',label:'Статус',type:'select',value:o?.status??'NEW',disabled:readonly,options:choices.map(s=>[s,statusNames[s]])},
  {name:'vip',label:'VIP-обслуживание',type:'checkbox',value:o?.vip,disabled:readonly},
  {name:'tags',label:'Теги через запятую',value:o?.tags.join(', '),max:1000,wide:true,disabled:readonly,help:locked?'Состав можно менять только у нового заказа. Статус, VIP и теги — по правилам обслуживания.':'Дата и приоритет определяются автоматически.'}
 ],async v=>{await api('/orders'+(o?'/'+o.id:''),{method:o?'PUT':'POST',body:{...v,tableNumber:Number(v.tableNumber),total:Number(v.total),tags:v.tags.split(',').map(x=>x.trim()).filter(Boolean),version:o?.version??null}});await loadOrders();notify('Заказ сохранён');},!readonly);
}
action($('addOrder'),()=>orderForm());
function customerForm(c=null){form(c?'Изменить клиента':'Новый клиент',[
 {name:'name',label:'Имя',value:c?.name,required:true,max:100,wide:true},{name:'phone',label:'Телефон',value:c?.phone,required:true,max:12,help:'Формат: +79001234567'},
 {name:'active',label:'Активен',type:'checkbox',value:c?.active??true}
],async v=>{await api('/customers'+(c?'/'+c.id:''),{method:c?'PUT':'POST',body:{...v,version:c?.version??null}});await loadCustomers();notify('Клиент сохранён');});}
action($('addCustomer'),()=>customerForm());
async function loadNotes(order){state.noteOrder=order;$('notesTitle').textContent='Заметки · '+order.externalId;const notes=await api('/orders/'+order.id+'/notes');const list=$('notesList');list.replaceChildren();
 for(const note of notes){const card=node('article',undefined,'note-card');card.append(node('strong',(note.pinned?'📌 ':'')+note.authorName),node('small',date(note.createdAt)),node('p',note.body));
  if(edit()&&(admin()||note.authorId===state.user.id)){const actions=node('div',undefined,'toolbar');actions.append(button('Изменить',()=>noteForm(note)),button('Удалить',async()=>{if(!confirm('Удалить заметку?'))return;await api('/orders/'+order.id+'/notes/'+note.id,{method:'DELETE'});await loadNotes(order);}));card.append(actions);}list.append(card);
 }
 if(!notes.length)list.append(node('p','Заметок пока нет','muted'));$('addNote').hidden=!edit();if(!$('notesDialog').open)$('notesDialog').showModal();
}
function noteForm(note=null){const o=state.noteOrder;form(note?'Изменить заметку':'Новая заметка',[{name:'body',label:'Текст',type:'textarea',value:note?.body,required:true,max:4000,wide:true},{name:'pinned',label:'Закрепить',type:'checkbox',value:note?.pinned}],async v=>{await api('/orders/'+o.id+'/notes'+(note?'/'+note.id:''),{method:note?'PUT':'POST',body:{...v,version:note?.version??null}});await loadNotes(o);});}
action($('addNote'),()=>noteForm());$('closeNotes').addEventListener('click',()=>$('notesDialog').close());
async function loadAnalytics(){const a=await api('/analytics/summary');const cards=$('metrics');cards.replaceChildren();for(const [title,value]of [['Всего заказов',a.total],['Активные',a.active],['В архиве',a.archived],['VIP-заказы',a.vip],['Средняя сумма',money(a.averageTotal)],['Выручка',money(a.paidRevenue)]]){const c=node('article',undefined,'metric');c.append(node('p',title),node('strong',value));cards.append(c);}
 const groups=$('groups');groups.replaceChildren();for(const [title,values,names]of [['По клиентам',a.byCustomer,{}],['По статусам',a.byStatus,statusNames],['По приоритету',a.byPriority,priorityNames]]){const article=node('article');article.append(node('h3',title));for(const [key,value]of Object.entries(values)){const row=node('div',undefined,'group-row');row.append(node('span',names[key]||key),node('strong',value));article.append(row);}groups.append(article);}}
action($('refreshAnalytics'),loadAnalytics);
async function loadUsers(){const data=await api('/admin/users?page='+state.usersPage+'&size=20&sort=email,asc');const body=$('usersBody');body.replaceChildren();for(const user of data.content){const tr=node('tr');const identity=node('td',user.displayName);identity.append(node('small',user.email));tr.append(identity,node('td',user.roles.map(r=>roleNames[r]).join(', ')),node('td',(user.enabled?'Активен':'Отключён')+(user.passwordChangeRequired?' · временный пароль':'')));const td=node('td');const actions=node('div',undefined,'actions');actions.append(button('Изменить',()=>userForm(user)),button('Сбросить пароль',()=>resetPassword(user)));td.append(actions);tr.append(td);body.append(tr);}empty(body,4);$('usersPageLabel').textContent=`Страница ${data.totalPages?data.page+1:0} из ${data.totalPages} · всего ${data.totalElements}`;lock($('usersPrev'),data.first);lock($('usersNext'),data.last);}
function userForm(user=null){const role=user?.roles.includes('ADMIN')?'ADMIN':user?.roles.includes('EDITOR')?'EDITOR':'VIEWER';const fields=[{name:'displayName',label:'Имя',value:user?.displayName,required:true,max:160},{name:'email',label:'Email',type:'email',value:user?.email,required:true,max:254},{name:'role',label:'Уровень доступа',type:'select',value:role,options:Object.entries(roleNames)}];if(user)fields.push({name:'enabled',label:'Активен',type:'checkbox',value:user.enabled});else fields.push({name:'temporaryPassword',label:'Временный пароль',type:'password',required:true,help:'От 12 символов: заглавные и строчные буквы, цифра, спецсимвол. До 72 байт UTF-8.'});
 form(user?'Изменить пользователя':'Новый пользователь',fields,async v=>{const body={email:v.email,displayName:v.displayName,roles:[v.role]};if(user){body.enabled=v.enabled;body.version=user.version;}else body.temporaryPassword=v.temporaryPassword;await api('/admin/users'+(user?'/'+user.id:''),{method:user?'PUT':'POST',body});await loadUsers();notify('Пользователь сохранён');});}
function resetPassword(user){form('Временный пароль · '+user.displayName,[{name:'temporaryPassword',label:'Новый временный пароль',type:'password',required:true,wide:true,help:'Сообщите пароль пользователю. При входе потребуется его заменить.'}],async v=>{await api('/admin/users/'+user.id+'/reset-password',{method:'POST',body:v});await loadUsers();notify('Пароль сброшен. Старые токены отозваны.');});}
action($('addUser'),()=>userForm());action($('usersPrev'),async()=>{state.usersPage--;await loadUsers();});action($('usersNext'),async()=>{state.usersPage++;await loadUsers();});
async function loadAudit(){const params=new URLSearchParams(new FormData($('auditFilter')));params.set('page',state.auditPage);params.set('size',20);const data=await api('/admin/audit?'+params);const body=$('auditBody');body.replaceChildren();for(const e of data.content){const tr=node('tr');tr.append(node('td',date(e.occurredAt)),node('td',e.actorEmail||'Вход / система'),node('td',e.eventType),node('td',e.summary),node('td',e.correlationId||'—'));body.append(tr);}empty(body,5);$('auditPageLabel').textContent=`Страница ${data.totalPages?data.page+1:0} из ${data.totalPages} · событий ${data.totalElements}`;lock($('auditPrev'),data.first);lock($('auditNext'),data.last);}
$('auditFilter').addEventListener('submit',e=>{e.preventDefault();state.auditPage=0;loadAudit().catch(e=>notify(e.message,true));});action($('auditPrev'),async()=>{state.auditPage--;await loadAudit();});action($('auditNext'),async()=>{state.auditPage++;await loadAudit();});
function passwordForm(initial=false){const fields=[];if(!initial)fields.push({name:'currentPassword',label:'Текущий пароль',type:'password',required:true,wide:true});fields.push({name:'newPassword',label:'Новый пароль',type:'password',required:true,wide:true,help:'От 12 символов, верхний и нижний регистр, цифра и спецсимвол; до 72 байт UTF-8.'},{name:'repeat',label:'Повторите новый пароль',type:'password',required:true,wide:true});form(initial?'Замените временный пароль':'Смена пароля',fields,async v=>{if(v.newPassword!==v.repeat)throw new Error('Пароли не совпадают');await api('/auth/'+(initial?'change-initial-password':'change-password'),{method:'POST',body:initial?{newPassword:v.newPassword}:{currentPassword:v.currentPassword,newPassword:v.newPassword}});await fetch('/api/auth/logout',{method:'POST',credentials:'same-origin',headers:{'Content-Type':'application/json'},body:'{}'});signedOut();$('loginError').textContent='Пароль изменён. Войдите с новым паролем.';});}
action($('passwordButton'),()=>passwordForm(false));
action($('exportButton'),async()=>{const blob=await api('/orders/export?'+filters(),{blob:true});const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download='orders.csv';a.click();setTimeout(()=>URL.revokeObjectURL(url),5000);notify('CSV подготовлен к сохранению');});
function resetPreview(){state.preview=null;lock($('applyCsv'),true);$('csvResult').replaceChildren();}
action($('importButton'),()=>{resetPreview();$('csvDialog').showModal();});$('closeCsv').addEventListener('click',()=>$('csvDialog').close());$('csvFile').addEventListener('change',resetPreview);$('csvMode').addEventListener('change',resetPreview);
action($('previewCsv'),async()=>{const file=$('csvFile').files[0];if(!file)throw new Error('Выберите CSV-файл');const form=new FormData();form.append('file',file);form.append('mode',$('csvMode').value);const p=await api('/orders/import/preview',{method:'POST',body:form});state.preview=p.previewId;lock($('applyCsv'),p.validRows===0);const result=$('csvResult');result.replaceChildren(node('strong',`Всего строк: ${p.totalRows}. Корректных: ${p.validRows}. Ошибочных: ${p.invalidRows}.`));for(const issue of p.issues)result.append(node('p',`Строка ${issue.row}: ${issue.message}`,'error'));});
action($('applyCsv'),async()=>{if(!state.preview)throw new Error('Сначала проверьте файл');const id=state.preview;state.preview=null;const result=await api('/orders/import/apply',{method:'POST',body:{previewId:id}});lock($('applyCsv'),true);const n=$('csvResult');n.replaceChildren(node('strong',`Создано: ${result.created}. Обновлено: ${result.updated}. Пропущено: ${result.skipped}.`));for(const issue of result.issues)n.append(node('p',`Строка ${issue.row}: ${issue.message}`,'error'));await loadOrders();});
refresh().then(ok=>ok?activate():signedOut()).catch(e=>{signedOut();$('loginError').textContent=e.message;});
