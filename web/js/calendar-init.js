function calendarInit()
{
	$.datepicker.regional['ru'] = 
	{
		'dateFormat':'dd.mm.yy',
		clearText: 'Стереть', 
		clearStatus: '',
		closeText: 'Закрыть', 
		closeStatus: 'Закрыть без изменений',
		prevText: '&lt;Пред.', 
		prevStatus: 'Предыдущий месяц',
		nextText: 'След.&gt;', 
		nextStatus: 'Следующий месяц',
		currentText: 'Сегодня', 
		currentStatus: 'Сегодня',
		monthNames: ['Январь','Февраль','Март','Апрель','Май','Июнь',
			'Июль','Август','Сентябрь','Октябрь','Ноябрь','Декабрь'],
		monthNamesShort: ['Янв','Фев','Мар','Апр','Май','Июн',
			'Июл','Авг','Сен','Окт','Ноя','Дек'],
		monthStatus: 'Другой месяц', 
		yearStatus: 'Другой год',
		weekHeader: 'Нед', 
		weekStatus: '',
		dayNames: ['Воскресенье','Понедельник','Вторник','Среда','Четверг','Пятница','Суббота'],
		dayNamesShort: ['Вск','Пнд','Втр','Срд','Чтв','Птн','Сбт'],
		dayNamesMin: ['Вс','Пн','Вт','Ср','Чт','Пт','Сб'],
		dayStatus: 'Utiliser DD comme premier jour de la semaine', 
		dateStatus: 'Choisir le DD, MM d',
		firstDay: 1, 
		initStatus: 'Выберите дату', isRTL: false
	};
			
	$.datepicker.setDefaults($.datepicker.regional['ru']);
			
	$.datepicker._gotoToday = function(id) {
		var target = $(id);
		var inst = this._getInst(target[0]);
		if (this._get(inst, 'gotoCurrent') && inst.currentDay) {
				inst.selectedDay = inst.currentDay;
				inst.drawMonth = inst.selectedMonth = inst.currentMonth;
				inst.drawYear = inst.selectedYear = inst.currentYear;
		}
		else {
				var date = new Date();
				inst.selectedDay = date.getDate();
				inst.drawMonth = inst.selectedMonth = date.getMonth();
				inst.drawYear = inst.selectedYear = date.getFullYear();
				// the below two lines are new
				this._setDateDatepicker(target, date);
				this._selectDate(id, this._getDateDatepicker(target));
		}
		this._notifyChange(inst);
		this._adjustDate(target);
	};
}
