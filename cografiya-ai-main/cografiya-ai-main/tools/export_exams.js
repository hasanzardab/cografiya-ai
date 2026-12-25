// node tools/export_exams.js  ->  tools/exams.json  (saytın js/exams-data.js faylından)
global.window = {};
eval(require('fs').readFileSync(__dirname + '/exams-data.js', 'utf8'));
require('fs').writeFileSync(__dirname + '/exams.json', JSON.stringify(window.EXAMS));
