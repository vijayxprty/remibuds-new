// Artwork from the approved Starlight navigation. Only the four buttons and Add accept taps.
const outlines = [
  "<svg xmlns=\"http://www.w3.org/2000/svg\" class=\"ui-icon outline\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.9\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\" focusable=\"false\"><rect x=\"3.25\" y=\"5\" width=\"17.5\" height=\"16\" rx=\"4\"/><path d=\"M7.7 3v4M16.3 3v4M3.5 10h17\"/><path stroke-width=\"2.75\" d=\"M8 15.4h.03M12 15.4h.03M16 15.4h.03\"/></svg>",
  "<svg xmlns=\"http://www.w3.org/2000/svg\" class=\"ui-icon outline\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.9\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\" focusable=\"false\"><path d=\"M3.4 4.5v5h5M3.7 9.3a8.6 8.6 0 1 1 .45 6.4M12 7.5v4.8l3 1.9\"/></svg>",
  "<svg xmlns=\"http://www.w3.org/2000/svg\" class=\"ui-icon outline\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.9\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\" focusable=\"false\"><path d=\"m2.8 5.7 1.55 1.6 2.85-3M11 6h10M2.8 12l1.55 1.6 2.85-3M11 12.3h10M2.8 18.3l1.55 1.6 2.85-3M11 18.6h10\"/></svg>",
  "<svg xmlns=\"http://www.w3.org/2000/svg\" class=\"ui-icon outline\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.9\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\" focusable=\"false\"><path d=\"M3 7h9.7M18.3 7H21M21 17h-9.7M5.7 17H3\"/><circle cx=\"15.5\" cy=\"7\" r=\"2.75\"/><circle cx=\"8.5\" cy=\"17\" r=\"2.75\"/></svg>"
];
const filled = [
  "<svg xmlns=\"http://www.w3.org/2000/svg\" class=\"ui-icon solid\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.9\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\" focusable=\"false\"><path stroke-width=\"2.1\" d=\"M7.7 2.7v4M16.3 2.7v4\"/><path stroke=\"none\" fill=\"currentColor\" fill-rule=\"evenodd\" d=\"M6.8 4.5h10.4Q22 4.5 22 9.3v7.8q0 4.8-4.8 4.8H6.8Q2 21.9 2 17.1V9.3Q2 4.5 6.8 4.5ZM4 9h16v1.7H4Zm3.1 7.1 2.35 2.35q.78.78 1.56 0l5.3-5.05-1.46-1.47-4.62 4.36-1.7-1.67Z\"/></svg>",
  "<svg xmlns=\"http://www.w3.org/2000/svg\" class=\"ui-icon solid\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.9\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\" focusable=\"false\"><path fill=\"currentColor\" stroke=\"none\" fill-rule=\"evenodd\" d=\"M4.05 6.7A9.65 9.65 0 1 1 3.2 16.2l2.1-.94A7.4 7.4 0 1 0 5.97 8H9v2.4H2.49a.8.8 0 0 1-.8-.8V3.41h2.36z\"/><path stroke-width=\"2.45\" d=\"M12 7.8V12l3 2.1\"/></svg>",
  "<svg xmlns=\"http://www.w3.org/2000/svg\" class=\"ui-icon solid\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.9\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\" focusable=\"false\"><path stroke-width=\"2.45\" d=\"m2.8 5.7 1.55 1.6 2.85-3M11 6h10M2.8 12l1.55 1.6 2.85-3M11 12.3h10M2.8 18.3l1.55 1.6 2.85-3M11 18.6h10\"/></svg>",
  "<svg xmlns=\"http://www.w3.org/2000/svg\" class=\"ui-icon solid\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.9\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\" focusable=\"false\"><path stroke-width=\"2.4\" d=\"M3 7h18M3 17h18\"/><g fill=\"currentColor\"><circle cx=\"15.5\" cy=\"7\" r=\"2.75\"/><circle cx=\"8.5\" cy=\"17\" r=\"2.75\"/></g></svg>"
];
const stars = "<svg xmlns=\"http://www.w3.org/2000/svg\" class=\"glints\" viewBox=\"0 0 64 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.9\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\" focusable=\"false\"><g fill=\"currentColor\" stroke=\"none\"><path d=\"M6 8Q6.7 13 11 13.7 6.7 14.4 6 19.5 5.3 14.4 1 13.7 5.3 13 6 8M57 0Q57.7 6 63 7 57.7 8 57 14 56.3 8 51 7 56.3 6 57 0\"/><circle cx=\"50\" cy=\"20\" r=\"1.5\"/><circle cx=\"14\" cy=\"4\" r=\"1.4\"/></g></svg>";
const screens=['Today','History','Routines','Settings'];
export function navigation(page, hasEntries, icon) {
 const showAdd=page==='Today'&&hasEntries;
 return `${showAdd?`<button type="button" class="day-fab" id="add" aria-label="Add routine or to-do"><span class="btn-label">${icon('plus')}</span></button>`:''}
 <nav class="star-nav" aria-label="Main navigation">
 ${screens.map((item,index)=>{
   const current=page===item;
   return `<button type="button" data-page="${item}" ${current?'class="selected" aria-current="page"':''}>
    <span class="mark" aria-hidden="true">${current?filled[index]+stars:outlines[index]}</span>
    <span class="btn-label">${item==='Settings'?'More':item}</span>
   </button>`
 }).join('')}
 </nav>`
}
